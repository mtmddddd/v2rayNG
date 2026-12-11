package com.v2ray.ang.ui.mobile.main.component

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Locale

class JaghCountryTest {

    @Test
    fun `country code shows flag and full name`() {
        val shown = formatJaghCountry("DE", Locale.ENGLISH)
        assertTrue(shown.startsWith("\uD83C\uDDE9\uD83C\uDDEA"))
        assertTrue(shown.contains("Germany"))
    }

    @Test
    fun `country code is uppercased before lookup`() {
        val shown = formatJaghCountry("us", Locale.ENGLISH)
        assertTrue(shown.contains("United States"))
    }

    @Test
    fun `already full name passes through`() {
        assertEquals("Germany", formatJaghCountry("Germany", Locale.ENGLISH))
    }

    @Test
    fun `blank country shows dashes`() {
        assertEquals("--", formatJaghCountry(null, Locale.ENGLISH))
        assertEquals("--", formatJaghCountry("  ", Locale.ENGLISH))
    }
}
