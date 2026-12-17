package com.br.salesly.tasks.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TaskDateFilterTest {
    private val cuiaba = ZoneId.of("America/Cuiaba")

    @Test fun usesDeviceDayAcrossUtcBoundary() {
        val task = task("2026-11-28T02:00:00Z")
        assertTrue(task.isDueOn(LocalDate.of(2026, 11, 27), cuiaba))
        assertFalse(task.isDueOn(LocalDate.of(2026, 11, 28), cuiaba))
    }

    @Test fun excludesPlaceholderDates() {
        assertFalse(task("2026-11-27T12:00:00Z", hasDueDate = false)
            .isDueOn(LocalDate.of(2026, 11, 27), cuiaba))
    }

    @Test fun includesChosenDateWithoutCustomerConfirmation() {
        assertTrue(task("2026-11-27T12:00:00Z", confirmed = false)
            .isDueOn(LocalDate.of(2026, 11, 27), cuiaba))
    }

    @Test fun excludesMissingDateFlag() {
        assertFalse(task("2026-11-27T12:00:00Z", hasDueDate = null)
            .isDueOn(LocalDate.of(2026, 11, 27), cuiaba))
    }

    private fun task(dueAt: String, confirmed: Boolean = true, hasDueDate: Boolean? = true) = TaskItem(
        id = "task", customerId = null, customerName = "", consultantId = "consultant",
        reason = "Contato", dueAt = dueAt, createdAt = "2026-11-26T12:00:00Z",
        dateConfirmed = confirmed, timeConfirmed = true, status = "pending", priority = "normal",
        channel = null, customerPhone = null, inFollowUp = false, suggestion = null,
        customerStatus = null, customerUsername = null, lastCustomerMsgAt = null,
        suggestionWasSent = false, hasDueDate = hasDueDate
    )
}
