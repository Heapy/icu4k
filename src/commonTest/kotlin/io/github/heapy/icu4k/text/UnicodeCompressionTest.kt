package io.github.heapy.icu4k.text

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UnicodeCompressionTest {
    @Test fun compressionVectorsAndArrayRanges() {
        for ((text, hex) in listOf(
            "" to "",
            "Hello" to "48656c6c6f",
            "Καλημέρα" to "1ffbaac1cbc7ccbdd1c1",
            "こんにちは" to "1593d3aba1af",
            "汉字漢字" to "0f6c495b576f225b57",
            "世界 A" to "0f4e16754ce02041",
            "Привет" to "129fc0b8b2b5c2",
            "😀ABC" to "0fd83dde00e0414243",
            "\u0001\u001f" to "0101011f",
            "\ue000\ue100\uf200" to "0ff0e000f0e100f0f200",
            "水💧火" to "0f6c34d83ddca7706b",
        )) {
            val bytes = hex.hexToByteArray()
            assertContentEquals(bytes, UnicodeCompressor.compress(text))
            assertEquals(text, UnicodeDecompressor.decompress(bytes))
            assertContentEquals(bytes, UnicodeCompressor.compress(("x" + text + "x").toCharArray(), 1, text.length + 1))
            val padded = byteArrayOf(0) + bytes + byteArrayOf(0)
            assertContentEquals(text.toCharArray(), UnicodeDecompressor.decompress(padded, 1, padded.lastIndex))
        }
    }

    @Test fun splitWindowDefinitionAndReset() {
        val decoder = UnicodeDecompressor()
        val used = IntArray(1)
        val output = CharArray(4)
        assertEquals(0, decoder.decompress("0be1".hexToByteArray(), 0, 2, used, output, 0, 4))
        assertEquals(2, used[0])
        assertEquals(2, decoder.decompress("ec80".hexToByteArray(), 0, 2, used, output, 1, 4))
        assertEquals(2, used[0])
        assertEquals("😀", output.concatToString(1, 3))
        decoder.reset()
        assertEquals(1, decoder.decompress(byteArrayOf(-128), 0, 1, used, output, 0, 4))
        assertEquals('\u0080', output[0])
        assertFailsWith<IllegalArgumentException> {
            decoder.decompress(byteArrayOf(), 0, 0, null, output, 0, 1)
        }
        assertFailsWith<IllegalArgumentException> {
            UnicodeCompressor().compress(charArrayOf('A'), 0, 1, null, ByteArray(4), 1, 4)
        }
    }
}
