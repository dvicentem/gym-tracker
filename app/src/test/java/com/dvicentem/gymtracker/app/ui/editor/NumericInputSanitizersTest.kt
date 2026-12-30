package com.dvicentem.gymtracker.app.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class NumericInputSanitizersTest {

    @Test
    fun `sanitizeIntegerInput keeps only digits`() {
        assertEquals("12", sanitizeIntegerInput("1a2b"))
    }

    @Test
    fun `sanitizeIntegerInput caps at two digits`() {
        assertEquals("99", sanitizeIntegerInput("999"))
    }

    @Test
    fun `sanitizeIntegerInput on empty input stays empty`() {
        assertEquals("", sanitizeIntegerInput(""))
    }

    @Test
    fun `sanitizeDecimalInput keeps a single leading dot`() {
        assertEquals("12.5", sanitizeDecimalInput("12.5"))
    }

    @Test
    fun `sanitizeDecimalInput converts comma to dot`() {
        assertEquals("12.5", sanitizeDecimalInput("12,5"))
    }

    @Test
    fun `sanitizeDecimalInput allows only one separator`() {
        assertEquals("12.5", sanitizeDecimalInput("12.5.6"))
    }

    @Test
    fun `sanitizeDecimalInput allows only one decimal digit`() {
        assertEquals("12.5", sanitizeDecimalInput("12.56"))
    }

    @Test
    fun `sanitizeDecimalInput accepts weights over 100 kg`() {
        assertEquals("142.5", sanitizeDecimalInput("142,5"))
    }

    @Test
    fun `sanitizeDecimalInput accepts the maximum weight`() {
        assertEquals("999.9", sanitizeDecimalInput("999.9"))
    }

    @Test
    fun `sanitizeDecimalInput caps integer part at three digits`() {
        assertEquals("999", sanitizeDecimalInput("9999"))
    }

    @Test
    fun `sanitizeDecimalInput allows a trailing dot`() {
        assertEquals("12.", sanitizeDecimalInput("12."))
    }
}
