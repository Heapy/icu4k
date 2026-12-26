package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharsetBocu1Test {
    @Test fun pivotChangesAndPartialOutputMatchIcu4j() {
        val vectors = listOf(
            "abc" to "b1b2b3",
            "A\tB C" to "9109922093",
            "漢字 あいうえお 한글" to "fb569333172024e0af6466686a20fb8f823b6b",
            "京A京\n京 京" to "fb346324ae24fb34630afb34632025b9",
            "😀a😀😀" to "fcff5d230191fcff5d50",
            "\udbff\udfffA" to "fe19b45421f058f9",
            "A𐀀B" to "91fbef36241c99",
            "नमस्ते" to "d92a7e889d7497",
        )
        val encoder = CharsetBocu1Encoder()
        val decoder = CharsetBocu1Decoder()
        for ((text, hex) in vectors) {
            val expected = hex.hexToByteArray()
            val source = CharsetCharBuffer(text.toCharArray())
            val bytes = BinaryBuffer(ByteArray(expected.size))
            for (end in 1..expected.size) {
                bytes.limit = end
                val result = encoder.encode(source, bytes, null, true)
                assertEquals(end == expected.size, result.isUnderflow(), text)
                assertEquals(end, bytes.position, text)
            }
            assertContentEquals(expected, bytes.bytes, text)
            val chars = CharsetCharBuffer(CharArray(text.length))
            for (index in expected.indices) {
                val input = BinaryBuffer(byteArrayOf(expected[index]))
                val result = decoder.decode(input, chars, null, index == expected.lastIndex)
                assertTrue(result.isUnderflow(), text)
            }
            assertEquals(text, chars.array.concatToString(0, chars.position))
        }
    }

    @Test fun invalidTrailLengthDependsOnWhetherTheLeadWasBuffered() {
        val decoder = CharsetBocu1Decoder()
        val output = CharsetCharBuffer(CharArray(4))
        fun decode(vararg input: Byte) = decoder.decode(BinaryBuffer(input), output, null, false)
        val pair = decode(-48, 0)
        assertTrue(pair.isMalformed())
        assertEquals(2, pair.length())
        decoder.reset()
        assertTrue(decode(-48).isUnderflow())
        val split = decode(0)
        assertTrue(split.isMalformed())
        assertEquals(1, split.length())
        assertEquals(2, decoder.invalidCharLength)
        assertTrue(decode(-1, -111).isUnderflow())
        assertEquals('A', output.array[0])
    }
}
