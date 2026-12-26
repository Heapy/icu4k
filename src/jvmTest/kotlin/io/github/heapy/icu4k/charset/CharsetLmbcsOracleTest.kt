package io.github.heapy.icu4k.charset

import kotlin.test.Test
import kotlin.test.assertEquals

class CharsetLmbcsOracleTest {
    private val options = listOf(1, 2, 3, 4, 5, 6, 8, 11, 16, 17, 18, 19)

    private fun oracle(option: Int): StreamingCodecOracle {
        val codec = CharsetLmbcs(option, com.ibm.icu.util.ULocale.getDefault().baseName)
        return StreamingCodecOracle("LMBCS-$option", { codec.Decoder() }, { codec.Encoder() })
    }

    @Test fun everyUnitAndLocaleGroupMatchesSource() {
        val type = Class.forName("com.ibm.icu.charset.CharsetLMBCS")
        val group = type.getDeclaredMethod("FindLMBCSUniRange", Char::class.javaPrimitiveType).apply { isAccessible = true }
        val locale = type.getDeclaredMethod("FindLMBCSLocale", String::class.java).apply { isAccessible = true }
        for (c in 0..65535) {
            assertEquals((group.invoke(null, c.toChar()) as Short).toInt(), CharsetLmbcs.groupForUnit(c.toChar()), "cp=$c")
        }
        for (name in listOf(null, "zhTW", "zh_CN", "", "ja_JP", "ar_SA") +
            ('a'..'z').flatMap { a -> ('a'..'z').map { b -> "$a$b" } }) {
            assertEquals((locale.invoke(null, name) as Short).toInt(), CharsetLmbcs.groupForLocale(name), name)
        }
    }

    @Test fun allUtf16UnitsAndEachLeadByteAcrossOptimizationGroupsMatchSource() {
        val units = CharArray(65536) { it.toChar() }.concatToString()
        for (option in options) {
            val codec = oracle(option)
            codec.encode(units, units.length, 3 * units.length, CharsetCodingErrorAction.REPORT)
            for (b in 0..255) {
                val input = byteArrayOf(b.toByte(), 0xa2.toByte(), 0x41)
                codec.decode(input, 3, 4, CharsetCodingErrorAction.REPORT)
                codec.decode(input, 1, 2, CharsetCodingErrorAction.REPLACE)
            }
        }
    }

    @Test fun exceptionsAmbiguousCharactersAndSplitUnitsMatchSource() {
        val texts = listOf(
            "", "\u0000\u0019\t\r\n\u001b\u007f\u0080\u009f", "Aé£±¶§×÷", "ΩЖאعกŁİ", "😀",
            "日本語 中文 한글", "\u0100\u3400\u4e00\uf600\uf601", "A\u00ad\u00a8\u2500\u2666",
            0xd800.toChar().toString(), "\ufffe\uffff",
        )
        val bytes = listOf(
            byteArrayOf(), byteArrayOf(1), byteArrayOf(1, 0x41), byteArrayOf(7), byteArrayOf(0x20, 0x19),
            byteArrayOf(15, 0, 15, 31, 15, 32, 15, -1), byteArrayOf(20, -10, -1, 20, 0, 65),
            byteArrayOf(20, -1, -2), byteArrayOf(20, -1, -1), byteArrayOf(20, -10),
            byteArrayOf(16, 16, -80, 16, -126, -96), byteArrayOf(0x13, -42, -48, -1, 0, 1, 2),
        )
        for (option in listOf(1, 5, 16, 19)) oracle(option).compareStreams(texts, bytes)
    }
}
