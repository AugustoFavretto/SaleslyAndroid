package com.br.salesly.salete.data

import com.br.salesly.salete.domain.SaleteAttachment
import com.br.salesly.salete.domain.SaletePage
import com.br.salesly.tasks.data.TaskRepository
import org.json.JSONObject
import java.time.Instant

/** Shares the native task session and token refresh flow. */
internal class SaleteRepository(private val api: TaskRepository) {
    fun history(): SaletePage = api.authenticatedJson("GET", "/salete/chat/messages?limit=100").toSaleteHistory()

    fun send(id: String, text: String?, actionId: String?, files: List<TaskRepository.MultipartFile>,
             createdAt: String = Instant.now().toString()): SaletePage {
        val attachments = files.map { SaleteAttachment(it.name, it.contentType, it.bytes.size.toLong()) }
        val response = if (files.isEmpty()) {
            val body = JSONObject().put("message_id", id)
            text?.let { body.put("text", it) }
            actionId?.let { body.put("action_id", it) }
            api.authenticatedJson("POST", "/salete/chat/messages", body)
        } else {
            val fields = buildMap {
                put("message_id", id)
                text?.let { put("text", it) }
                actionId?.let { put("action_id", it) }
            }
            api.authenticatedMultipart("/salete/chat/messages", fields, files)
        }
        return response.toSaleteResult(id, text, actionId, attachments, createdAt)
    }

    fun status(id: String, text: String?, actionId: String?, files: List<TaskRepository.MultipartFile>,
               createdAt: String): SaletePage =
        api.authenticatedJson("GET", "/salete/chat/messages/$id")
            .toSaleteResult(id, text, actionId,
                files.map { SaleteAttachment(it.name, it.contentType, it.bytes.size.toLong()) }, createdAt)
}
