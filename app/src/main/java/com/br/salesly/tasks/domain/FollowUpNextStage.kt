package com.br.salesly.tasks.domain

internal data class FollowUpNextStage(
    val stageId: String?, val title: String?, val day: Int?, val dueAt: String?,
    val autoSend: Boolean, val sendTime: String?
)
