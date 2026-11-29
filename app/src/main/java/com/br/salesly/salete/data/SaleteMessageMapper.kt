package com.br.salesly.salete.data

import com.br.salesly.salete.domain.SaleteMessage
import com.br.salesly.salete.domain.SaletePage
import org.json.JSONObject

internal fun JSONObject.toSaleteMessage(): SaleteMessage = SaleteMessage(
    id = getString("id"),
    role = getString("role"),
    type = getString("type"),
    text = optString("text").takeUnless { it.isBlank() || it == "null" },
    durationMs = optLong("durationMs").takeIf { has("durationMs") && !isNull("durationMs") },
    createdAt = getString("createdAt"),
    status = optString("status", "sent")
)

internal fun JSONObject.toSaletePage(): SaletePage {
    val data = getJSONObject("data")
    val array = data.getJSONArray("messages")
    return SaletePage((0 until array.length()).map { array.getJSONObject(it).toSaleteMessage() },
        data.optString("nextCursor").takeUnless { it.isBlank() || it == "null" })
}
