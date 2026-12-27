package com.wakit.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class PhoneNumberTest {
    private fun good(digits: String) = Number.Good(digits)

    @Test
    fun `every way to write a number gives the same one`() {
        listOf(
            "050-234-5678",
            "0502345678",
            "+972 50 234 5678",
            "+972-50-2345678",
            "\u202A+972 50-234-5678\u202C",
            "٠٥٠٢٣٤٥٦٧٨",
        ).forEach { assertEquals(it, good("972502345678"), readNumber(it, "IL")) }
        assertEquals("The plus wins over the country", good("972502345678"), readNumber("+972502345678", "US"))
        assertEquals(good("12015550123"), readNumber("(201) 555-0123", "US"))
    }

    @Test
    fun wrongNumberIsExplained() {
        listOf("", "   ", "abc", "+").forEach { assertEquals(it, Number.Missing, readNumber(it, "IL")) }
        listOf("050", "123456789012345678", "+12", "+0123456789").forEach {
            assertEquals(it, Number.Wrong, readNumber(it, "IL"))
        }
    }

    @Test
    fun `countries have names in each language, and are found by a part`() {
        val hebrew = countries(Locale.forLanguageTag("he"))
        assertEquals(listOf("IL"), hebrew.matching("ישראל").map { it.code })
        val english = countries(Locale.ENGLISH)
        assertEquals(listOf("IL"), english.matching(" isra").map { it.code })
        assertEquals(emptyList<Country>(), english.matching("nowhere"))
        assertTrue(english.size > 200)
    }
}
