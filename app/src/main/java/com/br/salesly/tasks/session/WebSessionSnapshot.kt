package com.br.salesly.tasks.session

import org.json.JSONObject
import org.json.JSONTokener

/** A same-origin WebView snapshot. It never travels through a web message listener. */
internal class WebSessionSnapshot(val user: JSONObject, val tokens: JSONObject) {
    val userId: String get() = user.optString("id")
    val refreshToken: String get() = tokens.optString("refreshToken")

    fun matches(serverUser: JSONObject): Boolean =
        userId.isNotBlank() && userId == serverUser.optString("id") &&
            user.optString("role") == serverUser.optString("role") &&
            normalized(user, "tenantId") == normalized(serverUser, "tenantId") &&
            normalized(user, "consultantId") == normalized(serverUser, "consultantId")

    companion object {
        fun fromJavascriptResult(result: String): WebSessionSnapshot? = runCatching {
            val encoded = JSONTokener(result).nextValue() as? String ?: return null
            val json = JSONObject(encoded)
            val user = json.getJSONObject("user")
            val tokens = json.getJSONObject("tokens")
            if (user.optString("role") !in setOf("admin_global", "master", "owner", "empresa", "gestor", "consultor", "individual") ||
                user.optString("id").isBlank() || tokens.optString("accessToken").isBlank() ||
                tokens.optString("refreshToken").isBlank()) return null
            WebSessionSnapshot(user, tokens)
        }.getOrNull()

        private fun normalized(json: JSONObject, key: String): String =
            json.optString(key).takeUnless { it == "null" }.orEmpty()
    }
}
