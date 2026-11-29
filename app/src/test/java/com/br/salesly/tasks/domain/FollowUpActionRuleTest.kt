package com.br.salesly.tasks.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowUpActionRuleTest {
    @Test fun outcomeRemainsAvailableForCompletedStageButRemovalRequiresRosterMembership() {
        val completed = task().copy(status = "done", inFollowUp = false)
        assertTrue(canPerformFollowUpAction(completed, false, false, false, false))
        assertFalse(canPerformFollowUpAction(completed, true, false, false, false))
    }

    @Test fun endedOrPrivateWorkflowCannotBeChanged() {
        val task = task()
        assertFalse(canPerformFollowUpAction(task.copy(isFollowUpWorkflow = false), false, false, false, false))
        assertFalse(canPerformFollowUpAction(task, false, false, true, false))
        assertFalse(canPerformFollowUpAction(task, false, false, false, true))
        assertFalse(canPerformFollowUpAction(task, false, true, false, false))
        assertFalse(canPerformFollowUpAction(task.copy(followUpStageId = null), false, false, false, false))
    }

    private fun task() = TaskItem("task", "customer", "Ana", "consultant", "Contato",
        "2026-11-29T12:00:00Z", "2026-11-28T12:00:00Z", true, true,
        "pending", "normal", null, null, true, null, null, null, null, false,
        followUpStageId = "stage", isFollowUpWorkflow = true)
}
