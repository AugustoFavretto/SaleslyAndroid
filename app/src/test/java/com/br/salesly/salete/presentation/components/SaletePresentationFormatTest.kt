package com.br.salesly.salete.presentation.components

import com.br.salesly.salete.domain.SaleteMessage
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaletePresentationFormatTest {
    @Test fun formatsBoldWithoutAsterisks() {
        val text = saleteRichText("Vou **Buscar Arthur** agora.")
        assertEquals("Vou Buscar Arthur agora.", text.text)
        assertEquals(1, text.spanStyles.size)
        assertEquals("Buscar Arthur", text.text.substring(text.spanStyles[0].start, text.spanStyles[0].end))
        val screenshotText = saleteRichText("Augusto, concluí a tarefa *Buscar Arthur* da Hellen Brito.")
        assertEquals("Augusto, concluí a tarefa Buscar Arthur da Hellen Brito.", screenshotText.text)
        assertEquals(1, screenshotText.spanStyles.size)
        assertEquals("Buscar Arthur", screenshotText.text.substring(
            screenshotText.spanStyles[0].start, screenshotText.spanStyles[0].end))
    }

    @Test fun translatesStatusAndFormatsDate() {
        assertEquals("Concluída", saleteCardStatus(JSONObject("""{"type":"task","status":"COMPLETED"}""")))
        assertEquals("seg, 30 nov · 18:15", saleteCardDate("2026-11-30", "18:15"))
    }

    @Test fun undoIsSecondary() {
        assertFalse(saletePrimaryAction("Desfazer", "secondary"))
        assertFalse(saletePrimaryAction("Desfazer", null))
        assertTrue(saletePrimaryAction("Enviar", null))
        assertTrue(saletePrimaryAction("Confirmar", null))
    }

    @Test fun readsQuickRepliesAsMessageText() {
        val reply = JSONObject("""{"quick_replies":["Avisar um dia antes",{"label":"Já paguei","text":"valor interno"},{"text":"Ligar às 14h"}]}""")
        assertEquals(listOf("Avisar um dia antes", "Já paguei", "Ligar às 14h"), saleteQuickReplies(reply))
    }

    @Test fun resolvesActionLabelFromPreviousCard() {
        val reply = SaleteMessage("reply", "assistant", "text", "Pronto", null, "2026-12-15T10:00:00Z",
            reply = JSONObject("""{"cards":[{"buttons":[{"id":"a_5dmipd5m","label":"Desfazer"}]}]}"""))
        val action = SaleteMessage("action", "user", "text", null, null, "2026-12-15T10:01:00Z",
            actionId = "a_5dmipd5m")
        assertEquals("Desfazer", saleteActionLabel(listOf(reply, action), action))
    }
}
