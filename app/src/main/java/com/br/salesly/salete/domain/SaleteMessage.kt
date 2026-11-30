package com.br.salesly.salete.domain

import org.json.JSONObject

internal data class SaleteAttachment(val name: String, val contentType: String, val size: Long)

internal data class SaleteMessage(
    val id: String,
    val role: String,
    val type: String,
    val text: String?,
    val durationMs: Long?,
    val createdAt: String,
    val status: String = "sent",
    val actionId: String? = null,
    val attachments: List<SaleteAttachment> = emptyList(),
    val reply: JSONObject? = null
)
