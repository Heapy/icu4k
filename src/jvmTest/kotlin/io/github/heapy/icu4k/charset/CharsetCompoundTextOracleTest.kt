package io.github.heapy.icu4k.charset

import kotlin.test.Test

class CharsetCompoundTextOracleTest {
    private val ct = CharsetCompoundText()
    private val oracle = StreamingCodecOracle("x11-compound-text", { ct.Decoder() }, { ct.Encoder() })
    private val escapes = listOf(
        "-A", "-M", "-F", "-G", "$)A", "$)B", "$)C", "$)D", "$)G", "$)H", "$)I", "%G",
        "-L", "-H", "-D", "-T", "-B", "-C", "-_", "-b",
    ).map { ("\u001b" + it).encodeToByteArray() }

    @Test fun changesOfScriptAndPartialDesignationsMatchSource() {
        val lead = 0xd800.toChar()
        val trail = 0xdc00.toChar()
        val texts = listOf(
            "", "ABC\n", "ačĈŴŒ", "ไทยĀΩعאЯİ", "AЖB", "£ € Ł", "€€éé", "\u0000\u0080\u001b",
            "日本語 中文 한글", "字漢A", "A日本語B", "𐀀😀", "😀a😀", "a$lead", "$trail", "$lead" + "B",
            "עברית عربي", "\u00ad\u034f\u200d", "\ufffe\uffff", "←Ᵽ\u2015\u2017\u203e\u2116",
        )
        val bytes = escapes.map { it + byteArrayOf(65, -93, -23, 27, 45, 65, 66) } +
            listOf("", "A", "\u001b", "\u001bZ", "\u001b-Aabc\u001b-", "\u001b$)", "\u001b$)A\u001b-A")
                .map { it.encodeToByteArray() }
        oracle.compareStreams(texts, bytes)
    }

    @Test fun allBmpMappingsAndBytesInEachDesignationMatchSource() {
        val text = CharArray(65536) { it.toChar() }.concatToString()
        oracle.encode(text, text.length, 6 * text.length, CharsetCodingErrorAction.REPLACE)
        for (prefix in escapes) for (value in 0..255) {
            val input = prefix + byteArrayOf(value.toByte(), -95, 27, 45, 65, 66)
            oracle.decode(input, input.size, 16, CharsetCodingErrorAction.REPORT)
        }
    }
}
