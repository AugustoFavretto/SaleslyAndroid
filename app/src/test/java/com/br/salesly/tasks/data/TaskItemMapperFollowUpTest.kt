package com.br.salesly.tasks.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskItemMapperFollowUpTest {
    @Test fun readsStageNumberAndRosterDetails() {
        val task = taskJson("""
            "follow_up_stage_id":"stage-3",
            "followUpStage":{"position":2,"title":"Retomar proposta"},
            "customer":{"name":"Ana","inFollowUp":true,"isFollowUpWorkflow":true,
              "followUp":{"followUpStartedAt":"2026-11-25T12:00:00Z",
                "nextStage":{"stageId":"stage-4","title":"Enviar mensagem","day":4,
                  "dueAt":"2026-11-30T12:00:00Z","autoSend":true,"sendTime":"10:30"}}}
        """).toTaskItem()

        assertTrue(task.isFollowUpTask)
        assertEquals(3L, task.followUpStepNumber)
        assertEquals("Retomar proposta", task.followUpStage?.title)
        assertTrue(task.inFollowUp)
        assertEquals(true, task.isFollowUpWorkflow)
        assertEquals("2026-11-25T12:00:00Z", task.followUp?.followUpStartedAt)
        assertEquals("Enviar mensagem", task.followUp?.nextStage?.title)
        assertEquals("10:30", task.followUp?.nextStage?.sendTime)
    }

    @Test fun keepsBadgeWithoutNumberWhenPositionIsMissingOrInvalid() {
        val missing = taskJson("""
            "follow_up_stage_id":"stage-1", "followUpStage":{"title":"Primeiro contato"},
            "customer":{"name":"Ana","inFollowUp":false}
        """).toTaskItem()
        val invalid = taskJson("""
            "follow_up_stage_id":"stage-1", "followUpStage":{"position":"2"},
            "customer":{"name":"Ana","inFollowUp":false}
        """).toTaskItem()

        assertTrue(missing.isFollowUpTask)
        assertNull(missing.followUpStepNumber)
        assertNull(invalid.followUpStepNumber)
        assertFalse(missing.inFollowUp)
    }

    @Test fun completedTaskKeepsStageButReadsEndedWorkflow() {
        val ended = taskJson("""
            "follow_up_stage_id":"stage-2",
            "followUpStage":{"position":1},
            "customer":{"name":"Ana","inFollowUp":false,"isFollowUpWorkflow":false}
        """, status = "done").toTaskItem()
        val rosterWithoutStage = taskJson("""
            "customer":{"name":"Ana","inFollowUp":true,"isFollowUpWorkflow":true}
        """).toTaskItem()

        assertTrue(ended.done)
        assertTrue(ended.isFollowUpTask)
        assertEquals(false, ended.isFollowUpWorkflow)
        assertEquals(2L, ended.followUpStepNumber)
        assertFalse(rosterWithoutStage.isFollowUpTask)
    }

    @Test fun readsCustomerListeningStateForTaskDetail() {
        val paused = taskJson(""""customer":{"name":"Ana","aiEnabled":false}""").toTaskItem()
        val listening = taskJson(""""customer":{"name":"Ana","aiEnabled":true}""").toTaskItem()
        val unknown = taskJson(""""customer":{"name":"Ana"}""").toTaskItem()

        assertEquals(false, paused.customerAiEnabled)
        assertEquals(true, listening.customerAiEnabled)
        assertNull(unknown.customerAiEnabled)
    }

    private fun taskJson(extra: String, status: String = "pending"): JSONObject = JSONObject("""
        {"id":"task-1","customerId":"customer-1","consultantId":"consultant-1",
         "reason":"Retomar contato","dueAt":"2026-11-29T12:00:00Z",
         "createdAt":"2026-11-28T12:00:00Z","status":"$status",$extra}
    """.trimIndent())
}
