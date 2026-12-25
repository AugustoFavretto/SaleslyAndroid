package com.br.salesly.push

import java.net.URI

internal sealed interface PushDestination {
    data class Web(val url: String) : PushDestination
    data class Native(val path: String) : PushDestination
    data class OverdueTask(val id: String) : PushDestination
    data object Home : PushDestination

    companion object {
        val keys = listOf("type", "destination", "url", "deepLink", "taskId")

        fun from(data: Map<String, String?>, nativePath: (URI) -> String?): PushDestination {
            return when (data["destination"]) {
                "webview" -> panelUri(data["url"])?.let { Web(it.toString()) }
                "native" -> panelUri(data["deepLink"])?.let(nativePath)?.let(::Native)
                null -> OverdueTaskPayload.taskId(data)?.let(::OverdueTask)
                    ?: panelUri(data["url"])?.let { Web(it.toString()) }
                else -> null
            } ?: Home
        }

        private fun panelUri(value: String?): URI? {
            val uri = value?.let { runCatching { URI(it) }.getOrNull() } ?: return null
            if (!uri.scheme.equals("https", true) ||
                !uri.host.equals("salesly.com.br", true) ||
                uri.userInfo != null || uri.port !in listOf(-1, 443)) return null
            val path = uri.path
            if (uri.rawPath != "/app" && !uri.rawPath.startsWith("/app/")) return null
            if (path.split('/').any { it == "." || it == ".." } ||
                Regex("%2f|%5c", RegexOption.IGNORE_CASE).containsMatchIn(uri.rawPath)) return null
            return uri
        }
    }
}
