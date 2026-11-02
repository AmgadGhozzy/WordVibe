package com.venom.wordvibe.ui.designsystem

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

/**
 * D4 contract: every digit WordVibe renders is Arabic-Indic. Mixed ٤/9 output is
 * a defect this test exists to catch — no western digit may survive formatting.
 */
class NumeralFormatterContractTest {

    @Test
    fun `every western digit maps to its arabic-indic counterpart`() {
        val western = "0123456789"
        val arabic = "٠١٢٣٤٥٦٧٨٩"
        western.forEachIndexed { index, c ->
            assertEquals(arabic[index].toString(), NumberFormatter.toArabicDigits(c.toString()))
        }
    }

    @Test
    fun `multi-digit numbers convert in place`() {
        assertEquals("٢١٤", NumberFormatter.formatInt(214))
        assertEquals("٠", NumberFormatter.formatInt(0))
        assertEquals("٤٥", NumberFormatter.formatInt(45))
    }

    @Test
    fun `mixed arabic text normalises with no western digits left`() {
        val mixed = "٤ أيام و 9 كلمات"
        val out = NumberFormatter.toArabicDigits(mixed)
        assertFalse(out.any { it in '0'..'9' })
        assertEquals("٤ أيام و ٩ كلمات", out)
    }

    @Test
    fun `fraction keeps slash and orders numerator over denominator`() {
        assertEquals("٦/١٠", NumberFormatter.formatFraction(6, 10))
        assertEquals("١٢/١٢", NumberFormatter.formatFraction(12, 12))
    }

    @Test
    fun `percent uses the arabic percent sign`() {
        assertEquals("٦٢٪", NumberFormatter.formatPercent(62))
        assertEquals("٩٠٪", NumberFormatter.formatPercent(90))
    }

    @Test
    fun `non-digit characters pass through unchanged`() {
        val text = "obtain /əbˈteɪn/ — فعل بلا أرقام"
        assertEquals(text, NumberFormatter.toArabicDigits(text))
    }
}
