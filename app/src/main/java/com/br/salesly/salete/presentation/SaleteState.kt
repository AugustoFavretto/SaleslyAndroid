package com.br.salesly.salete.presentation

import com.br.salesly.salete.domain.SaleteMessage
import com.br.salesly.tasks.data.TaskRepository

internal data class SaleteState(
    val messages: List<SaleteMessage> = emptyList(),
    val draft: String = "",
    val loading: Boolean = false,
    val sending: Boolean = false,
    val waitingForReply: Boolean = false,
    val attachments: List<TaskRepository.MultipartFile> = emptyList(),
    val usedActions: Set<String> = emptySet(),
    val usedQuickReplies: Set<String> = emptySet(),
    val error: String? = null,
    val sendError: String? = null,
    val loaded: Boolean = false
)
