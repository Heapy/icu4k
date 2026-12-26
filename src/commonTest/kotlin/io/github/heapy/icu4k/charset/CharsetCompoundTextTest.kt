package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharsetCompoundTextTest {
    @Test fun scriptChangesSelectTheSameTablesAsIcu4j() {
        for ((text, hex) in listOf(
            "LATIN" to "4c4154494e",
            "ačĈŴŒ" to "611b2d42e81b2d43c61b2d5fd01b2d62bc",
            "ไทยĀΩعאЯİ" to "1b2d54e4b7c21b2d44c01b2d46d91b2d47d91b2d48e01b2d4ccf1b2d4ddd",
            "€€éé" to "1b2d62a4a41b2d41e9e9",
            "A日本語B" to "411b242942c6fccbdcb8ec1b2d4142",
            "עברית عربي" to "1b2d48f2e1f8e9fa1b2d41201b2d47d9d1c8ea",
        )) {
            val codec = CharsetICU.forNameICU("x11-compound-text")
            val bytes = hex.hexToByteArray()
            assertContentEquals(bytes, codec.encode(text))
            assertEquals(text, CharsetICU.forNameICU("x11-compound-text").decode(bytes))
        }
    }

    @Test fun partialEscapeAndDesignationSurviveResetBetweenDirections() {
        val codec = CharsetICU.forNameICU("x11-compound-text")
        val decoder = codec.newDecoder()
        val out = CharsetCharBuffer(CharArray(3))
        for (byte in "1b2d4cb6".hexToByteArray()) {
            assertTrue(decoder.decode(BinaryBuffer(byteArrayOf(byte)), out).isUnderflow())
        }
        assertEquals('Ж', out.array[0])
        decoder.reset()
        assertContentEquals("1b2d4141".hexToByteArray(), codec.encode("A"))
    }
}
