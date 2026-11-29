package com.br.salesly.salete.presentation

import com.br.salesly.salete.domain.SaleteMessage

internal data class SaleteState(
    val messages: List<SaleteMessage> = emptyList(),
    val draft: String = "",
    val loading: Boolean = false,
    val loadingOlder: Boolean = false,
    val sending: Boolean = false,
    val waitingForReply: Boolean = false,
    val nextCursor: String? = null,
    val error: String? = null,
    val sendError: String? = null,
    val loaded: Boolean = false
)
