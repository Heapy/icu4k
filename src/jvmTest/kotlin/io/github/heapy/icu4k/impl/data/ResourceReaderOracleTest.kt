// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.data

import com.ibm.icu.impl.data.ResourceReader as SourceReader
import com.ibm.icu.impl.data.TokenIterator as SourceIterator
import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ResourceReaderOracleTest {
    private val samples = listOf(
        "", "\uFEFF# input\n  one\t two\rthree\r\n  # last\n", "\uffef# data\n\u200eabc  \r\n",
        "first#rest\n'quoted # comment' \"\" 'a\\'b' x\\u0020y", "x\\U0001f600 #\n'a\\x{3a3}'",
        "e\\u0xx0", "  'unterminated", "plain \n 'a'\"b\"#comment\n\nend", "a".repeat(8192) + "\r\nend",
    )

    @Test
    fun tokenBoundariesMessagesAndPositions() {
        for (text in samples) {
            val bytes = text.encodeToByteArray()
            val a = SourceIterator(SourceReader(bytes.inputStream(), "test", "UTF-8"))
            val b = TokenIterator(ResourceReader(bytes.inputStream(), "test", "UTF-8"))
            while (true) {
                val left = runCatching { a.next() }
                val right = runCatching { b.next() }
                assertEquals(left.exceptionOrNull()?.message, right.exceptionOrNull()?.message)
                assertEquals(left.getOrNull(), right.getOrNull())
                assertEquals(a.lineNumber, b.getLineNumber())
                assertEquals(a.describePosition(), b.describePosition())
                if (left.getOrNull() == null) break
            }
        }
    }

    @Test
    fun skippingLineCommentsAndClosingStream() {
        for (text in samples) for (trim in listOf(false, true)) {
            val bytes = text.encodeToByteArray()
            var closed = false
            val stream = object : ByteArrayInputStream(bytes) {
                override fun close() { closed = true }
            }
            val a = SourceReader(bytes.inputStream(), "test", "UTF-8")
            ResourceReader(stream, "test", "UTF-8").use { b ->
                while (true) {
                    val expected = a.readLineSkippingComments(trim)
                    assertEquals(expected, b.readLineSkippingComments(trim))
                    assertEquals(a.describePosition(), b.describePosition())
                    if (expected == null) break
                }
            }
            assertTrue(closed)
        }
    }

    @Test
    fun classRelativeDataReopens() {
        val name = "/com/ibm/icu/impl/duration/impl/data/index.txt"
        ResourceReader(SourceReader::class.java, name).use { r ->
            val first = r.readLineSkippingComments(true)
            r.reset()
            assertEquals(first, r.readLineSkippingComments(true))
        }
    }
}
