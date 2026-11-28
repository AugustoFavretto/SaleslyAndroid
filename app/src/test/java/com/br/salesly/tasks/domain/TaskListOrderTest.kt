package com.br.salesly.tasks.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskListOrderTest {
    @Test fun restoresFailedTasksInApiOrderEvenWhenRequestsFinishOutOfOrder() {
        val original = listOf("a", "b", "c", "d").map(::task)
        val order = original.mapIndexed { index, item -> item.id to index }.toMap()
        val afterOptimisticRemoval = listOf(original[0], original[3])

        val firstFailure = restoreTaskInOrder(afterOptimisticRemoval, original[2], order)
        val secondFailure = restoreTaskInOrder(firstFailure, original[1], order)

        assertEquals(listOf("a", "b", "c", "d"), secondFailure.map { it.id })
        assertEquals(secondFailure, restoreTaskInOrder(secondFailure, original[1], order))
    }

    private fun task(id: String) = TaskItem(id, "customer", "Cliente", "consultant", "Contato",
        "2026-11-27T12:00:00Z", "2026-11-26T12:00:00Z", true, true,
        "pending", "normal", null, null, false, null, null, null, null, false)
}
