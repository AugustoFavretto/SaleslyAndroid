package com.br.salesly.tasks.domain
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class TaskChannelRuleTest {
    private fun task(channel: String, lastMessage: String?): TaskItem = TaskItem(
        "task", "customer", "Cliente", "consultant", "Retomar", Instant.now().toString(),
        Instant.now().toString(), true, true, "pending", "alta", channel, null,
        false, null, null, null, lastMessage, false
    )

    @Test fun metaWindowClosesAfterTwentyFourHours() {
        assertTrue(task("instagram", Instant.now().minusSeconds(25 * 3600).toString()).channelWindowClosed)
        assertTrue(task("messenger", Instant.now().minusSeconds(25 * 3600).toString()).channelWindowClosed)
        assertFalse(task("instagram", Instant.now().minusSeconds(2 * 3600).toString()).channelWindowClosed)
    }

    @Test fun missingTimestampAndWhatsAppKeepReplyAvailable() {
        assertFalse(task("instagram", null).channelWindowClosed)
        assertFalse(task("whatsapp", Instant.now().minusSeconds(72 * 3600).toString()).channelWindowClosed)
    }

    @Test fun selectsEachChannelAndFallsBackToWhatsAppForLegacyCustomers() {
        assertEquals(TaskChannel.INSTAGRAM, TaskChannel.from("instagram"))
        assertEquals(TaskChannel.MESSENGER, TaskChannel.from("messenger"))
        assertEquals(TaskChannel.WHATSAPP, TaskChannel.from("whatsapp"))
        for (channel in listOf(null, "", "unknown")) {
            val legacy = task("whatsapp", null).copy(channel = channel, customerPhone = "+55 (65) 99999-0000")
            assertEquals(TaskChannel.WHATSAPP, legacy.communicationChannel)
            assertEquals("https://wa.me/5565999990000", legacy.channelUrl)
        }
        assertEquals("Instagram", TaskChannel.INSTAGRAM.label)
        assertEquals("Messenger", TaskChannel.MESSENGER.label)
        assertEquals("WhatsApp", TaskChannel.WHATSAPP.label)
    }

    @Test fun instagramUsesEncodedUsernameOrInboxWithoutRequiringPhone() {
        val instagram = task("instagram", null)
        assertEquals("https://ig.me/m/ana.silva", instagram.copy(customerUsername = " @ana.silva ").channelUrl)
        assertEquals("https://ig.me/m/ana%20%2F%3F%C3%A7", instagram.copy(customerUsername = "@ana /?ç").channelUrl)
        for (username in listOf(null, "", " ", "@")) {
            assertEquals("https://www.instagram.com/direct/inbox/", instagram.copy(customerUsername = username).channelUrl)
        }
        assertEquals("https://business.facebook.com/latest/inbox", task("messenger", null).channelUrl)
        assertNull(task("whatsapp", null).copy(customerPhone = "---").channelUrl)
    }
}
