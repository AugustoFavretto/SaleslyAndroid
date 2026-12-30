package com.br.salesly

import java.net.URI
import java.util.UUID
import org.json.JSONObject

internal data class NativeMetaOAuthRequest(val requestId: String, val authorizationUrl: String, val returnPath: String) {
    fun matchesDocument(document: String?): Boolean = isSaleslyDocument(document, returnPath)

    companion object {
        private val hosts = setOf("instagram.com", "www.instagram.com", "api.instagram.com",
            "facebook.com", "www.facebook.com", "m.facebook.com")

        fun requestId(body: JSONObject): String? {
            if (body.opt("version") != 1) return null
            val id = body.optString("requestId")
            return id.takeIf { runCatching { UUID.fromString(it).toString().equals(it, ignoreCase = true) }.getOrDefault(false) }
        }

        fun parse(body: JSONObject, document: String?): NativeMetaOAuthRequest? {
            if (body.optString("action") != "authorize") return null
            val id = requestId(body) ?: return null
            val provider = body.optString("provider").takeIf { it == "instagram" || it == "messenger" } ?: return null
            val path = "/app/settings/$provider"
            if (!isSaleslyDocument(document, path)) return null
            val text = body.optString("authorizationUrl")
            val uri = runCatching { URI(text) }.getOrNull() ?: return null
            if (!uri.scheme.equals("https", ignoreCase = true) || uri.host?.lowercase() !in hosts ||
                uri.rawUserInfo != null || uri.port !in listOf(-1, 443)) return null
            return NativeMetaOAuthRequest(id, text, path)
        }

        private fun isSaleslyDocument(document: String?, path: String): Boolean {
            val uri = runCatching { URI(document ?: return false) }.getOrNull() ?: return false
            return uri.scheme.equals("https", ignoreCase = true) && uri.host.equals("salesly.com.br", ignoreCase = true) &&
                uri.rawUserInfo == null && uri.port in listOf(-1, 443) && uri.rawPath == path
        }
    }
}
