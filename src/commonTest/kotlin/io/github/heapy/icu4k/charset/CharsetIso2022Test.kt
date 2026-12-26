package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharsetIso2022Test {
    @Test fun allTenVariantsRoundTripAcrossEveryByteBoundary() {
        for ((name, text, hex) in listOf(
            Triple("ISO-2022-JP", "AあいB", "411b2442242224241b284242"),
            Triple("ISO-2022-JP-1", "あ丂", "1b244224221b24284430211b2842"),
            Triple("ISO-2022-JP-2", "éα", "1b2e411b4e691b244226411b2842"),
            Triple("x-JIS7", "ｱ", "0e310f"),
            Triple("x-JIS8", "ｱ", "b1"),
            Triple("ISO-2022-CN", "中文", "1b2429410e56504e440f"),
            Triple("ISO-2022-CN-EXT", "中國", "1b2429410e56501b242947594f0f"),
            Triple("x-ISO-2022-CN-CNS", "中文", "1b2429470e446345460f"),
            Triple("ISO-2022-KR", "가A", "1b2429430e30210f41"),
            Triple("x-ibm-25546", "가A", "1b2429430e30210f41"),
        )) {
            val codec = CharsetICU.forNameICU(name)
            val bytes = hex.hexToByteArray()
            assertContentEquals(bytes, codec.newEncoder().encode(text), name)
            assertEquals(text, codec.newDecoder().decode(bytes), name)
            val decoder = codec.newDecoder()
            val out = CharsetCharBuffer(CharArray(text.length + 2))
            bytes.forEachIndexed { index, b ->
                assertTrue(decoder.decode(BinaryBuffer(byteArrayOf(b)), out, flush = index == bytes.lastIndex).isUnderflow())
            }
            assertEquals(text, out.array.concatToString(0, out.position), name)
        }
    }

    @Test fun errorRecoveryAndKoreanSubstitutionModes() {
        val jp = CharsetICU.forNameICU("ISO-2022-JP")
        assertEquals("\ufffd#B", jp.decode("1b2342".hexToByteArray()))
        assertEquals("\ufffd", jp.decode("1b24".hexToByteArray()))
        val ibm = CharsetICU.forNameICU("x-ibm-25546")
        assertEquals("1b2429431a0e25610f", ibm.encode("éα").toHexString())
        assertEquals("1b2429430e2f7e0f", ibm.encode("ｱ").toHexString())
    }
}
