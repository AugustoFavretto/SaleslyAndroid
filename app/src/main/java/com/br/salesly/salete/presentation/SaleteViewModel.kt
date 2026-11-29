package com.br.salesly.salete.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.salesly.salete.data.SaleteRepository
import com.br.salesly.salete.domain.SaleteMessage
import com.br.salesly.salete.domain.SaletePage
import com.br.salesly.tasks.data.TaskHttpException
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.withContext

internal class SaleteViewModel(private val repository: SaleteRepository) : ViewModel() {
    private val mutable = MutableStateFlow(SaleteState())
    val state = mutable.asStateFlow()
    private var pending: PendingMessage? = null

    fun closeSession() {
        viewModelScope.coroutineContext.cancelChildren()
        pending = null
        mutable.value = SaleteState()
    }

    fun open() { if (!mutable.value.loaded && !mutable.value.loading) refresh() }
    fun setDraft(value: String) { mutable.update { it.copy(draft = value) } }

    fun refresh() {
        if (mutable.value.loading) return
        mutable.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.history() } }
                .onSuccess { page -> mutable.update { it.copy(
                    messages = merge(page.messages, it.messages.filter { message -> message.status != "sent" }),
                    nextCursor = page.nextCursor, loaded = true, loading = false, error = null
                ) } }
                .onFailure { cause -> mutable.update { it.copy(loading = false, loaded = true, error = readableError(cause)) } }
        }
    }

    fun loadOlder() {
        val cursor = mutable.value.nextCursor ?: return
        if (mutable.value.loadingOlder) return
        mutable.update { it.copy(loadingOlder = true, error = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.history(cursor) } }
                .onSuccess { page -> mutable.update { it.copy(messages = merge(page.messages, it.messages),
                    nextCursor = page.nextCursor, loadingOlder = false) } }
                .onFailure { cause -> mutable.update { it.copy(loadingOlder = false, error = readableError(cause)) } }
        }
    }

    fun sendText() {
        val text = mutable.value.draft.trim().takeIf { it.isNotEmpty() } ?: return
        if (mutable.value.sending) return
        mutable.update { it.copy(draft = "") }
        send(PendingMessage.Text(UUID.randomUUID().toString(), text))
    }

    fun sendAudio(bytes: ByteArray, durationMs: Long) {
        if (mutable.value.sending || bytes.isEmpty() || durationMs <= 0) return
        send(PendingMessage.Audio(UUID.randomUUID().toString(), bytes, durationMs))
    }

    fun retry() { pending?.takeIf { !mutable.value.sending }?.let(::send) }

    private fun send(message: PendingMessage) {
        if (mutable.value.sending) return
        pending = message
        val preview = SaleteMessage(message.id, "user", message.type, (message as? PendingMessage.Text)?.text,
            (message as? PendingMessage.Audio)?.durationMs, Instant.now().toString(), "sending")
        mutable.update { it.copy(sending = true, sendError = null,
            messages = merge(it.messages.filterNot { item -> item.id == message.id }, listOf(preview))) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) {
                when (message) {
                    is PendingMessage.Text -> repository.sendText(message.text, message.id)
                    is PendingMessage.Audio -> repository.sendAudio(message.bytes, message.durationMs, message.id)
                }
            } }.onSuccess { page ->
                pending = null
                mutable.update { it.copy(sending = false, sendError = null,
                    messages = merge(it.messages.filterNot { item -> item.id == message.id }, page.messages),
                    waitingForReply = page.messages.none { item -> item.role == "assistant" }) }
                if (page.messages.none { it.role == "assistant" }) pollReply()
            }.onFailure { cause ->
                mutable.update { it.copy(sending = false, sendError = readableError(cause),
                    messages = it.messages.map { item -> if (item.id == message.id) item.copy(status = "failed") else item }) }
            }
        }
    }

    private fun pollReply() {
        viewModelScope.launch {
            repeat(20) {
                delay(3000)
                val result = runCatching { withContext(Dispatchers.IO) { repository.history() } }.getOrNull() ?: return@repeat
                val hasReply = result.messages.any { it.role == "assistant" &&
                    it.id !in mutable.value.messages.map(SaleteMessage::id) }
                mutable.update { state -> state.copy(messages = merge(state.messages, result.messages),
                    waitingForReply = !hasReply, nextCursor = result.nextCursor) }
                if (hasReply) return@launch
            }
            mutable.update { it.copy(waitingForReply = false) }
        }
    }

    private fun merge(first: List<SaleteMessage>, second: List<SaleteMessage>): List<SaleteMessage> =
        (first + second).associateBy { it.id }.values.sortedWith(compareBy<SaleteMessage> { it.createdAt }.thenBy { it.id })

    private fun readableError(cause: Throwable): String =
        if ((cause as? TaskHttpException)?.status == 404) "O chat da Salete ainda não está disponível no servidor."
        else cause.message ?: "Não foi possível falar com a Salete. Tente novamente."

    private sealed interface PendingMessage {
        val id: String
        val type: String
        data class Text(override val id: String, val text: String) : PendingMessage { override val type = "text" }
        data class Audio(override val id: String, val bytes: ByteArray, val durationMs: Long) : PendingMessage { override val type = "audio" }
    }
}
