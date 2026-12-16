package com.br.salesly.salete.data

import com.br.salesly.salete.domain.SaleteAttachment
import com.br.salesly.salete.domain.SaleteMessage
import com.br.salesly.salete.domain.SaletePage
import org.json.JSONObject
import java.time.Instant

private fun JSONObject.value(key: String): String? = optString(key).takeUnless { it.isBlank() || it == "null" }
private fun JSONObject.attachments(): List<SaleteAttachment> {
    val array = optJSONArray("attachments") ?: return emptyList()
    return (0 until array.length()).mapNotNull { index -> array.optJSONObject(index)?.let {
        SaleteAttachment(it.optString("name", "Arquivo"), it.optString("contentType"), it.optLong("size"))
    } }
}

private fun exchange(id: String, text: String?, actionId: String?, attachments: List<SaleteAttachment>,
                     reply: JSONObject, createdAt: String): List<SaleteMessage> {
    val userMessage = reply.optJSONObject("user_message")
    val transcripts = userMessage?.optJSONArray("transcripts")
    val transcription = transcripts?.let { array -> (0 until array.length()).mapNotNull { index ->
        val item = array.opt(index)
        when (item) {
            is JSONObject -> item.value("text") ?: item.value("transcript")
            is String -> item.takeIf(String::isNotBlank)
            else -> null
        }
    }.joinToString("\n").takeIf(String::isNotBlank) }
        ?: userMessage?.value("transcription")
    val type = if (attachments.any { it.contentType.startsWith("audio/") }) "audio" else "text"
    val userText = when {
        actionId != null -> null
        text != null -> text
        type == "audio" -> transcription
        else -> null
    }
    val assistant = reply.optJSONObject("reply") ?: JSONObject()
    return listOf(
        SaleteMessage(id, "user", type, userText, null, createdAt, actionId = actionId, attachments = attachments),
        SaleteMessage("$id:reply", "assistant", "text", assistant.value("text"), null, createdAt, reply = assistant)
    )
}

internal fun JSONObject.toSaleteHistory(): SaletePage {
    val array = getJSONArray("data")
    val messages = (0 until array.length()).flatMap { index ->
        val entry = array.getJSONObject(index)
        exchange(entry.getString("messageId"), entry.value("text"), entry.value("actionId"),
            entry.attachments(), entry.optJSONObject("reply") ?: JSONObject(), entry.value("createdAt") ?: Instant.now().toString())
    }
    return SaletePage(messages)
}

internal fun JSONObject.toSaleteResult(id: String, text: String?, actionId: String?,
                                      attachments: List<SaleteAttachment>, createdAt: String): SaletePage {
    if (optString("status") == "processing") return SaletePage(emptyList(), processing = true)
    require(optJSONObject("reply")?.optString("text")?.isNotBlank() == true) { "Resposta inválida da Salete" }
    return SaletePage(exchange(id, text, actionId, attachments, this, createdAt))
}
