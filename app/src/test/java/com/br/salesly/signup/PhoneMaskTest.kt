package com.br.salesly.signup

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneMaskTest {
    @Test fun formatsBrazilianMobileAndLandline() {
        assertEquals("(11) 99999-9999", PhoneMask.format("11999999999"))
        assertEquals("(11) 9999-9999", PhoneMask.format("1199999999"))
    }

    @Test fun stripsPunctuationAndLimitsToElevenDigits() {
        assertEquals("11999999999", PhoneMask.digits("(11) 99999-9999 77"))
        assertEquals("(11) 99999-9999", PhoneMask.format("(11) 99999-9999 77"))
    }
}
