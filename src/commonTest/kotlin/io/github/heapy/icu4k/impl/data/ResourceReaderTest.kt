// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.data

import io.github.heapy.icu4k.util.ICUUncheckedIOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ResourceReaderTest {
    @Test
    fun firstBlankLineSplitCrLfAndReset() {
        val long = "x".repeat(2046)
        val text = "\n$long\r\n\rnext\uFEFF\n" + "😀".repeat(4100)
        val reader = ResourceReader(text.encodeToByteArray(), "sample")
        reader.reset()
        repeat(2) {
            assertEquals("", reader.readLine())
            assertEquals(long, reader.readLine())
            assertEquals("", reader.readLine())
            assertEquals("next\uFEFF", reader.readLine())
            assertEquals("😀".repeat(4100), reader.readLine())
            assertNull(reader.readLine())
            assertEquals("sample:6", reader.describePosition())
            reader.reset()
        }
        reader.close()
        reader.close()
        assertFailsWith<ICUUncheckedIOException> { reader.readLine() }
        reader.reset()
        assertEquals("", reader.readLine())
        reader.close()
    }

    @Test
    fun commentsAndBom() {
        val text = "\uFEFF # heading\r\n\u200e# comment\r \t\n  text  \n"
        ResourceReader(text.encodeToByteArray(), "sample").use {
            assertEquals("text  ", it.readLineSkippingComments(true))
            assertEquals(4, it.getLineNumber())
            assertNull(it.readLineSkippingComments())
        }
        val bytes = byteArrayOf(0xe9.toByte())
        assertEquals("é", ResourceReader(bytes, "latin", "ISO-8859-1").use { it.readLine() })
        assertFailsWith<IllegalArgumentException> { ResourceReader("missing-resource.txt") }
    }

    @Test
    fun quotedTokensLeadingEscapesAndErrors() {
        val text = "# heading\n  \\u0041 x\\u0041 '' \"a b#c\" no\\ space # end\n'\\U0001F600'\n"
        ResourceReader(text.encodeToByteArray(), "input").use {
            val reader = TokenIterator(it)
            assertEquals("A", reader.next())
            assertEquals("input:2:1", reader.describePosition())
            assertEquals(listOf("xA", "", "a b#c", "no space", "😀"), generateSequence { reader.next() }.toList())
            assertNull(reader.next())
        }
        fun failure(s: String) = assertFailsWith<RuntimeException> {
            TokenIterator(ResourceReader(s.encodeToByteArray(), "sample")).next()
        }.message
        assertEquals("Invalid escape at sample:1:0", failure("\\uZZZZ"))
        assertEquals("Unterminated quote at sample:1:2", failure("  'bad"))
    }
}
