package io.github.heapy.icu4k.text

import com.ibm.icu.text.UnicodeCompressor as ReferenceEncoder
import com.ibm.icu.text.UnicodeDecompressor as ReferenceDecoder
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class UnicodeCompressionOracleTest {
    @Test fun allUtf16UnitsAndEveryTwoByteInputMatchSource() {
        val raw = CharArray(65536) { it.toChar() }
        val expected = ReferenceEncoder.compress(raw, 0, raw.size)
        assertContentEquals(expected, UnicodeCompressor.compress(raw, 0, raw.size))
        assertContentEquals(ReferenceDecoder.decompress(expected, 0, expected.size),
            UnicodeDecompressor.decompress(expected, 0, expected.size))
        for (high in 0..255) for (low in 0..255) {
            val bytes = byteArrayOf(high.toByte(), low.toByte())
            assertEquals(ReferenceDecoder.decompress(bytes), UnicodeDecompressor.decompress(bytes))
        }
    }

    @Test fun lookaheadAndIndexCountsAcrossBoundedOutput() {
        val random = Random(765)
        val raw = CharArray(4000) {
            when (it % 7) {
                0 -> random.nextInt(128)
                1 -> random.nextInt(0xe000, 0xf300)
                2 -> random.nextInt(256)
                3 -> random.nextInt(0x3400)
                else -> random.nextInt(0x10000)
            }.toChar()
        }
        val expected = ReferenceEncoder()
        val actual = UnicodeCompressor()
        for (width in listOf(4, 5, 6, 8, 41)) {
            expected.reset()
            actual.reset()
            var index = 2
            val l = IntArray(1)
            val r = IntArray(1)
            while (index < raw.size) {
                val left = ByteArray(width + 4)
                val right = ByteArray(width + 4)
                val limit = minOf(index + random.nextInt(1, 23), raw.size)
                assertEquals(expected.compress(raw, index, limit, l, left, 2, width + 2),
                    actual.compress(raw, index, limit, r, right, 2, width + 2), "start $index width $width")
                assertContentEquals(l, r)
                assertContentEquals(left, right)
                index += l[0]
            }
        }
    }

    @Test fun splitCommandAndSupplementaryWindowState() {
        val random = Random(123)
        val expected = ReferenceDecoder()
        val actual = UnicodeDecompressor()
        for (split in 1..8) {
            expected.reset()
            actual.reset()
            val read = IntArray(1)
            val used = IntArray(1)
            repeat(4000) { i ->
                val input = random.nextBytes(split + 2)
                val left = CharArray(28)
                val right = CharArray(28)
                assertEquals(expected.decompress(input, 1, split + 1, read, left, 2, 26),
                    actual.decompress(input, 1, split + 1, used, right, 2, 26), "split $split call $i")
                assertContentEquals(read, used)
                assertContentEquals(left, right)
            }
        }
    }
}
