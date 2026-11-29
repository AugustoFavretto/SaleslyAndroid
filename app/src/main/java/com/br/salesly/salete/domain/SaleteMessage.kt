package com.br.salesly.salete.domain

internal data class SaleteMessage(
    val id: String,
    val role: String,
    val type: String,
    val text: String?,
    val durationMs: Long?,
    val createdAt: String,
    val status: String = "sent"
)
