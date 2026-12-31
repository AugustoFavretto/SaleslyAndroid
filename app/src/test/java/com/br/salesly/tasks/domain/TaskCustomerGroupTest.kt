package com.br.salesly.tasks.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskCustomerGroupTest {
    @Test fun preservesFirstCustomerAppearanceAndTaskOrder() {
        val groups = groupTasksByCustomer(listOf(
            task("a", "client-2", "Bia"),
            task("b", null, ""),
            task("c", "client-1", "Ana"),
            task("d", "client-2", "Bia")
        ))

        assertEquals(listOf("client-2", "personal", "client-1"), groups.map { it.id })
        assertEquals(listOf("a", "d"), groups.first().tasks.map { it.id })
        assertEquals("Tarefas pessoais", groups[1].name)
    }

    @Test fun createsChannelLinksForCustomerTasks() {
        val base = task("a", "client-1", "Ana")
        assertEquals("https://wa.me/5565999990000",
            base.copy(channel = "whatsapp", customerPhone = "+55 (65) 99999-0000").channelUrl)
        assertEquals("https://www.instagram.com/direct/inbox/",
            base.copy(channel = "instagram", customerPhone = null).channelUrl)
        assertEquals("https://business.facebook.com/latest/inbox",
            base.copy(channel = "messenger", customerPhone = null).channelUrl)
        assertNull(base.copy(channel = "whatsapp", customerPhone = null).channelUrl)
        assertNull(base.copy(customerId = null, channel = "instagram").channelUrl)
    }

    @Test fun teamGroupsSeparateConsultantsWithTheSameCustomer() {
        val groups = groupTasksByCustomer(listOf(
            task("a", "client", "Ana").copy(consultantId = "one"),
            task("b", "client", "Ana").copy(consultantId = "two")
        ), byConsultant = true)
        assertEquals(2, groups.size)
        assertEquals(listOf("a"), groups[0].tasks.map { it.id })
        assertEquals(listOf("b"), groups[1].tasks.map { it.id })
    }

    private fun task(id: String, customerId: String?, customerName: String) = TaskItem(
        id = id, customerId = customerId, customerName = customerName, consultantId = "consultant",
        reason = "Contato", dueAt = "2026-11-27T12:00:00Z", createdAt = "2026-11-26T12:00:00Z",
        dateConfirmed = true, timeConfirmed = true, status = "pending", priority = "normal",
        channel = null, customerPhone = null, inFollowUp = false, suggestion = null,
        customerStatus = null, customerUsername = null, lastCustomerMsgAt = null,
        suggestionWasSent = false
    )
}
