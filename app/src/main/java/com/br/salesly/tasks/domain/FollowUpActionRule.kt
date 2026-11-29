package com.br.salesly.tasks.domain

internal fun canPerformFollowUpAction(task: TaskItem?, removing: Boolean, busy: Boolean,
                                      privateConversation: Boolean, conversationLoading: Boolean): Boolean =
    task != null && task.isFollowUpTask && task.customerId != null &&
        task.isFollowUpWorkflow != false && (!removing || task.inFollowUp) &&
        !busy && !privateConversation && !conversationLoading
