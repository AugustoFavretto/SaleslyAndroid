package com.br.salesly.salete.data

import com.br.salesly.salete.domain.SaletePage
import com.br.salesly.tasks.data.TaskRepository
import java.net.URLEncoder
import android.util.Base64
import java.util.UUID
import org.json.JSONObject

/** Uses the validated native session and refresh flow already shared with tasks. */
internal class SaleteRepository(private val api: TaskRepository) {
    fun history(cursor: String? = null): SaletePage {
        val query = cursor?.let { "&cursor=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
        return api.authenticatedJson("GET", "/salete/messages?limit=30$query").toSaletePage()
    }

    fun sendText(text: String, clientMessageId: String = UUID.randomUUID().toString()): SaletePage =
        api.authenticatedJson("POST", "/salete/messages", JSONObject()
            .put("clientMessageId", clientMessageId).put("type", "text").put("text", text)).toSaletePage()

    fun sendAudio(audio: ByteArray, durationMs: Long, clientMessageId: String = UUID.randomUUID().toString()): SaletePage =
        api.authenticatedJson("POST", "/salete/messages", JSONObject()
            .put("clientMessageId", clientMessageId).put("type", "audio")
            .put("audio", JSONObject().put("mimeType", "audio/mp4")
                .put("base64", Base64.encodeToString(audio, Base64.NO_WRAP))
                .put("durationMs", durationMs))).toSaletePage()
}
