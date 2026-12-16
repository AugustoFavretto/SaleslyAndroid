package com.br.salesly.salete.data

import com.br.salesly.salete.domain.SaleteAttachment
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaleteMessageMapperTest {
    @Test fun mapsHistoryWithAudioTranscriptionAndReply() {
        val page = JSONObject("""{"data":[{
          "messageId":"msg-12345678", "text":null, "actionId":null,
          "attachments":[{"name":"audio.m4a","contentType":"audio/mp4","size":2048}],
          "reply":{"user_message":{"transcripts":[{"text":"Ligar para Ana"}]},
                   "reply":{"text":"Anotei.","cards":[{"title":"Ligar para Ana", "buttons":[{"id":"a_12345678","label":"Desfazer"}]}]}},
          "createdAt":"2026-11-30T12:00:00Z"
        }]}""").toSaleteHistory()

        assertEquals(2, page.messages.size)
        assertEquals("audio", page.messages[0].type)
        assertEquals("Ligar para Ana", page.messages[0].text)
        assertEquals("Anotei.", page.messages[1].text)
        assertEquals("Ligar para Ana", page.messages[1].reply!!.getJSONArray("cards").getJSONObject(0).getString("title"))
        assertEquals("a_12345678", page.messages[1].reply!!.getJSONArray("cards").getJSONObject(0)
            .getJSONArray("buttons").getJSONObject(0).getString("id"))
    }

    @Test fun distinguishesProcessingFromCompletedSend() {
        val processing = JSONObject("""{"status":"processing"}""")
            .toSaleteResult("msg-12345678", "oi", null, emptyList(), "2026-11-30T12:00:00Z")
        val completed = JSONObject("""{"message_id":"msg-12345678","reply":{"text":"Olá"}}""")
            .toSaleteResult("msg-12345678", "oi", null, emptyList(), "2026-11-30T12:00:00Z")
        assertTrue(processing.processing)
        assertTrue(processing.messages.isEmpty())
        assertFalse(completed.processing)
        assertEquals("Olá", completed.messages[1].text)
    }

    @Test fun actionDoesNotUseUserMessageAsDisplayText() {
        val response = JSONObject("""{"reply":{"text":"Desfeito"},"user_message":{"text":"a_5dmipd5m"}}""")
        val user = response.toSaleteResult("action", null, "a_5dmipd5m", emptyList(), "2026-12-15T10:00:00Z")
            .messages.first()
        assertNull(user.text)
        assertEquals("a_5dmipd5m", user.actionId)
    }

    @Test fun audioUsesTranscription() {
        val response = JSONObject("""{"reply":{"text":"Entendi"},"user_message":{"transcripts":[{"text":"Lembrar amanhã"}]}}""")
        val user = response.toSaleteResult("audio", null, null,
            listOf(SaleteAttachment("audio.m4a", "audio/mp4", 10)), "2026-12-15T10:00:00Z")
            .messages.first()
        assertEquals("Lembrar amanhã", user.text)
    }
}
