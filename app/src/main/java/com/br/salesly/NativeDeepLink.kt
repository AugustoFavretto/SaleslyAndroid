package com.br.salesly

import java.net.URI

internal object NativeDeepLink {
    private val screens = setOf(
        "/login", "/cadastro", "/onboarding",
        "/app/salete", "/app/new-task", "/app/activities", "/app/connections"
    )
    private val tasksPath = Regex("/app/tasks(?:/[A-Za-z0-9_-]+)?")

    fun isTasksPath(path: String): Boolean = tasksPath.matches(path)

    fun path(link: String): String? {
        val uri = runCatching { URI(link) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true) ||
            !uri.host.equals("salesly.com.br", ignoreCase = true) ||
            uri.rawUserInfo != null || uri.port !in listOf(-1, 443)
        ) return null
        return uri.rawPath?.takeIf { it in screens || isTasksPath(it) }
    }
}
