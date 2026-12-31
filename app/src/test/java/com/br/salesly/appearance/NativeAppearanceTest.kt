package com.br.salesly.appearance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NativeAppearanceTest {
    @Test fun acceptsOnlySupportedWebThemes() {
        assertEquals("dark", NativeAppearance.parse("""{"version":1,"theme":"dark"}"""))
        assertEquals("light", NativeAppearance.parse("""{"version":1,"theme":"light"}"""))
        listOf("{}", "invalid", "null", """{"version":2,"theme":"dark"}""",
            """{"version":1,"theme":"system"}""", """{"version":1,"theme":true}""",
            """{"version":1.5,"theme":"dark"}""", """{"version":"1","theme":"dark"}""").forEach {
            assertNull(NativeAppearance.parse(it))
        }
    }
}
