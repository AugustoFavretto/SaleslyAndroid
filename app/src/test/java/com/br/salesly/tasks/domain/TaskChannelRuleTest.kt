package com.br.salesly.tasks.domain
import org.junit.Assert.assertFalse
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
}
