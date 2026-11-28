package com.br.salesly.push

import java.util.UUID

internal object OverdueTaskPayload {
    fun taskId(data: Map<String, String?>): String? {
        if (data["type"] != "task_overdue") return null
        val id = data["taskId"] ?: return null
        return runCatching { UUID.fromString(id).toString() }
            .getOrNull()?.takeIf { it.equals(id, ignoreCase = true) }
    }
}

/** Keeps a notification tap pending until the verified native session is ready. */
internal class OverdueTaskOpen {
    var pendingId: String? = null
        private set
    private var openingId: String? = null
    private var handledId: String? = null

    fun receive(id: String): Boolean {
        if (id == pendingId || id == openingId || id == handledId) return false
        pendingId = id
        return true
    }

    fun takeIfReady(sessionReady: Boolean): String? {
        if (!sessionReady || openingId != null) return null
        val id = pendingId ?: return null
        pendingId = null
        openingId = id
        return id
    }

    fun complete(id: String, keepPending: Boolean = false) {
        if (openingId != id) return
        openingId = null
        if (keepPending) pendingId = id else handledId = id
    }
}
