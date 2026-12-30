package com.dvicentem.gymtracker.app.import

import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset

private const val MAX_IMPORT_BYTES = 1_000_000

/** Reads the whole file as text, refusing big ones: any file can be picked, even a video. */
internal fun InputStream.readImportText(): String {
    val buffer = ByteArray(MAX_IMPORT_BYTES + 1)
    var size = 0
    while (size < buffer.size) {
        val read = read(buffer, size, buffer.size - size)
        if (read < 0) break
        size += read
    }
    if (size > MAX_IMPORT_BYTES) throw IOException("The file is over $MAX_IMPORT_BYTES bytes")
    return decodeImportText(buffer.copyOf(size))
}

/** UTF-8 or, when the bytes aren't valid UTF-8, the encoding Excel uses for CSV on a Spanish Windows. */
internal fun decodeImportText(bytes: ByteArray): String = try {
    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
} catch (_: CharacterCodingException) {
    String(bytes, Charset.forName("windows-1252"))
}
