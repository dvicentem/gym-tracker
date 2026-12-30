package com.dvicentem.gymtracker.app.import

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.charset.Charset

class ImportFileReaderTest {

    private fun read(bytes: ByteArray) = ByteArrayInputStream(bytes).readImportText()

    @Test
    fun `accents survive in UTF-8, with or without BOM, and in Excel's encoding`() {
        val text = "Tirón;Elevación;niño"

        assertEquals(text, read(text.toByteArray()))
        assertEquals(text, read("\uFEFF$text".toByteArray()))
        assertEquals(text, read(text.toByteArray(Charset.forName("windows-1252"))))
    }

    @Test
    fun `a file that is too big is refused`() {
        assertEquals(1_000_000, read(ByteArray(1_000_000) { 'a'.code.toByte() }).length)
        assertThrows(IOException::class.java) { read(ByteArray(1_000_001)) }
    }
}
