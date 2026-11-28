package com.br.salesly.tasks.bridge

import org.json.JSONObject
import java.util.UUID

internal data class NativeTaskRequest(val requestId: String, val taskId: String?) {
    companion object {
        private val idPattern = Regex("^[A-Za-z0-9_-]{1,128}$")

        fun parse(raw: String): NativeTaskRequest? {
            return try {
            val json = JSONObject(raw)
            if (json.optInt("version", -1) != 1) return null
            val requestId = json.optString("requestId")
            UUID.fromString(requestId)
            when (json.optString("action")) {
                "openTasks" -> if (json.optString("path") == "/app/tasks" && !json.has("taskId"))
                    NativeTaskRequest(requestId, null) else null
                "openTaskDetail" -> {
                    val id = json.optString("taskId")
                    if (idPattern.matches(id) && json.optString("path") == "/app/tasks/$id")
                        NativeTaskRequest(requestId, id) else null
                }
                else -> null
            }
            } catch (_: Exception) { null }
        }
    }
}
