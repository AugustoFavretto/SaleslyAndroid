package com.br.salesly.salete.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.salesly.salete.data.SaleteRepository
import com.br.salesly.salete.domain.SaleteAttachment
import com.br.salesly.salete.domain.SaleteMessage
import com.br.salesly.salete.domain.SaletePage
import com.br.salesly.tasks.data.TaskHttpException
import com.br.salesly.tasks.data.TaskRepository
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

internal class SaleteViewModel(private val repository: SaleteRepository) : ViewModel() {
    private val mutable = MutableStateFlow(SaleteState())
    val state = mutable.asStateFlow()
    private var pending: PendingMessage? = null
    private var polling: Job? = null

    fun closeSession() {
        viewModelScope.coroutineContext.cancelChildren()
        pending = null
        mutable.value = SaleteState()
    }

    fun open() { if (!mutable.value.loaded && !mutable.value.loading) refresh() }
    fun setDraft(value: String) { mutable.update { it.copy(draft = value.take(4000)) } }
    fun addAttachments(files: List<TaskRepository.MultipartFile>) {
        mutable.update { it.copy(attachments = (it.attachments + files).take(4)) }
    }
    fun removeAttachment(index: Int) { mutable.update { it.copy(attachments = it.attachments.filterIndexed { i, _ -> i != index }) } }

    fun refresh() {
        if (mutable.value.loading) return
        mutable.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { repository.history() } }
            if (!isActive) return@launch
            result
                .onSuccess { page -> mutable.update { it.copy(
                    messages = merge(page.messages, it.messages.filter { message ->
                        message.status != "sent" && page.messages.none { saved -> saved.id == message.id }
                    }),
                    usedActions = it.usedActions + restoredActions(page.messages),
                    loaded = true, loading = false, error = null
                ) } }
                .onFailure { cause -> mutable.update { it.copy(loading = false, loaded = true, error = readableError(cause)) } }
        }
    }

    fun sendText() {
        val state = mutable.value
        val text = state.draft.trim().takeIf(String::isNotEmpty)
        if ((text == null && state.attachments.isEmpty()) || state.sending || state.waitingForReply) return
        mutable.update { it.copy(draft = "", attachments = emptyList()) }
        send(PendingMessage(UUID.randomUUID().toString(), text, null, state.attachments))
    }

    fun sendQuickReply(messageId: String, text: String) {
        val answer = text.trim().takeIf(String::isNotEmpty) ?: return
        if (mutable.value.sending || mutable.value.waitingForReply || messageId in mutable.value.usedQuickReplies) return
        mutable.update { it.copy(usedQuickReplies = it.usedQuickReplies + messageId) }
        send(PendingMessage(UUID.randomUUID().toString(), answer, null, emptyList()))
    }

    fun sendAudio(bytes: ByteArray, durationMs: Long) {
        if (mutable.value.sending || mutable.value.waitingForReply || bytes.isEmpty() || durationMs <= 0) return
        if (bytes.size > 20_000_000) {
            mutable.update { it.copy(sendError = "O áudio excede 20 MB.") }
            return
        }
        send(PendingMessage(UUID.randomUUID().toString(), null, null,
            listOf(TaskRepository.MultipartFile("audio.m4a", "audio/mp4", bytes))))
    }

    fun sendAction(messageId: String, actionId: String, text: String? = null) {
        val key = "$messageId:$actionId"
        if (mutable.value.sending || mutable.value.waitingForReply || key in mutable.value.usedActions) return
        mutable.update { it.copy(usedActions = it.usedActions + key) }
        send(PendingMessage(UUID.randomUUID().toString(), text, actionId, emptyList(), sourceAction = key))
    }

    fun retry() {
        if (mutable.value.sending || mutable.value.waitingForReply) return
        pending?.let(::send)
    }

    private fun send(message: PendingMessage) {
        if (mutable.value.sending || mutable.value.waitingForReply) return
        pending = message
        val preview = SaleteMessage(message.id, "user",
            if (message.files.any { it.contentType.startsWith("audio/") }) "audio" else "text",
            message.text, null, message.createdAt, "sending", message.actionId,
            message.files.map { SaleteAttachment(it.name, it.contentType, it.bytes.size.toLong()) })
        mutable.update { it.copy(sending = true, waitingForReply = true, sendError = null,
            usedActions = message.sourceAction?.let { key -> it.usedActions + key } ?: it.usedActions,
            messages = merge(it.messages.filterNot { item -> item.id == message.id }, listOf(preview))) }
        viewModelScope.launch {
            val result = runCatching { withContext(Dispatchers.IO) {
                repository.send(message.id, message.text, message.actionId, message.files, message.createdAt)
            } }
            if (!isActive) return@launch
            result.onSuccess { page ->
                if (page.processing) {
                    mutable.update { it.copy(sending = false, waitingForReply = true,
                        messages = it.messages.map { item -> if (item.id == message.id) item.copy(status = "processing") else item }) }
                    pollReply(message)
                } else complete(message, page)
            }.onFailure { cause -> fail(message, cause) }
        }
    }

    private fun pollReply(message: PendingMessage) {
        polling?.cancel()
        polling = viewModelScope.launch {
            repeat(40) {
                delay(3000)
                val result = runCatching { withContext(Dispatchers.IO) {
                    repository.status(message.id, message.text, message.actionId, message.files, message.createdAt)
                } }
                if (!isActive) return@launch
                if (result.isSuccess) {
                    val page = result.getOrThrow()
                    if (!page.processing) { complete(message, page); return@launch }
                } else {
                    val cause = result.exceptionOrNull()!!
                    if (cause is TaskHttpException && cause.status in setOf(400, 401, 403, 409, 502)) {
                        fail(message, cause)
                        return@launch
                    }
                }
            }
            mutable.update { it.copy(waitingForReply = false, sendError = "A Salete ainda está processando. Toque em reenviar para consultar novamente.",
                messages = it.messages.map { item -> if (item.id == message.id) item.copy(status = "failed") else item }) }
        }
    }

    private fun complete(message: PendingMessage, page: SaletePage) {
        pending = null
        mutable.update { it.copy(sending = false, waitingForReply = false, sendError = null,
            messages = merge(it.messages.filterNot { item -> item.id == message.id }, page.messages)) }
    }

    private fun fail(message: PendingMessage, cause: Throwable) {
        val isFailedUpstream = (cause as? TaskHttpException)?.status == 502
        if (isFailedUpstream) pending = message.copy(id = UUID.randomUUID().toString(), createdAt = Instant.now().toString())
        if (message.sourceAction != null) mutable.update { it.copy(usedActions = it.usedActions - message.sourceAction) }
        mutable.update { it.copy(sending = false, waitingForReply = false, sendError = readableError(cause),
            messages = it.messages.map { item -> if (item.id == message.id) item.copy(status = "failed") else item }) }
    }

    private fun merge(first: List<SaleteMessage>, second: List<SaleteMessage>): List<SaleteMessage> =
        (first + second).associateBy { it.id }.values.sortedWith(compareBy<SaleteMessage> { it.createdAt }.thenBy { it.id })

    private fun restoredActions(messages: List<SaleteMessage>): Set<String> {
        val used = mutableSetOf<String>()
        val preceding = mutableListOf<SaleteMessage>()
        messages.forEach { message ->
            val action = message.actionId
            if (action != null) preceding.lastOrNull { assistant ->
                assistant.reply?.let { reply -> containsAction(reply, action) } == true
            }?.let { used += "${it.id}:$action" }
            preceding += message
        }
        return used
    }

    private fun containsAction(value: Any?, id: String): Boolean = when (value) {
        is org.json.JSONObject -> value.optString("id") == id || value.optString("action_id") == id ||
            value.keys().asSequence().any { containsAction(value.opt(it), id) }
        is org.json.JSONArray -> (0 until value.length()).any { containsAction(value.opt(it), id) }
        else -> false
    }

    private fun readableError(cause: Throwable): String =
        if ((cause as? TaskHttpException)?.status == 404) "O chat da Salete ainda não está disponível no servidor."
        else cause.message ?: "Não foi possível falar com a Salete. Tente novamente."

    private data class PendingMessage(val id: String, val text: String?, val actionId: String?,
                                      val files: List<TaskRepository.MultipartFile>,
                                      val createdAt: String = Instant.now().toString(), val sourceAction: String? = null)
}
