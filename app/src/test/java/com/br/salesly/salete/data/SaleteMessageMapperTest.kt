package com.br.salesly.salete.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SaleteMessageMapperTest {
    @Test fun mapsTextAudioAndPagination() {
        val page = JSONObject("""{"data":{"messages":[
          {"id":"1","role":"user","type":"audio","durationMs":2400,"createdAt":"2026-11-29T12:00:00Z"},
          {"id":"2","role":"assistant","type":"text","text":"Pode deixar.","createdAt":"2026-11-29T12:00:02Z"}
        ],"nextCursor":"older-1"}}""").toSaletePage()

        assertEquals(2, page.messages.size)
        assertEquals(2400L, page.messages[0].durationMs)
        assertNull(page.messages[0].text)
        assertEquals("Pode deixar.", page.messages[1].text)
        assertEquals("older-1", page.nextCursor)
    }

    @Test fun acceptsEndOfHistory() {
        val page = JSONObject("""{"data":{"messages":[],"nextCursor":null}}""").toSaletePage()
        assertNull(page.nextCursor)
    }
}
