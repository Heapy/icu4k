package io.github.heapy.icu4k.charset

import java.nio.CharBuffer
import kotlin.test.Test

class CharsetScsuOracleTest {
    private val scsu = CharsetScsu()
    private val oracle = StreamingCodecOracle("SCSU", { scsu.Decoder() }, { scsu.Encoder() })

    private fun encoded(text: String): ByteArray {
        val bytes = oracle.reference.newEncoder().encode(CharBuffer.wrap(text))
        return ByteArray(bytes.remaining()).also { bytes.get(it) }
    }

    @Test fun quotesWindowDefinitionsModeSwitchesAndSmallOutputMatchSource() {
        val hi = 0xd800.toChar()
        val lo = 0xdc00.toChar()
        val valid = listOf(
            "", "\u0000\u001a\u0001\n\t\r", "aΩЯ字漢العربية\n中文", "A京A", "あ漢い字う",
            "京字A5Z", "京😀a", "京字😀😀", "😀😀AB😀", "𠀀𠀁a", "𐀀𐀀𐀀😀😀", "😀𠀀京字😀\ue000",
            "\u0080\u009f\u00ff\u0100\u030f\u2800\u3000\u3080", "𝄞𝄞𝄞a漢字𝄞𝄞𝄞", "\udbff\udfff",
            "\ufeff\uffef\ufff0\uffff", "中文\ue000\uf200\uf300A", "हिन्दी বাংলা ಕನ್ನಡ தமிழ்", "한국어 日本語",
            "字\ud7ff\u3400A\u0001", "\u3000\u3001\u3041\u3042", "欧洲™Ω¥Ж你好대한민국",
        )
        val malformed = listOf("$hi", "$lo", "a$hi" + "A", "$hi$hi$lo", "漢字$hi", "漢字$lo", "a$hi")
        val bytes = valid.map { encoded(it) } + listOf(
            byteArrayOf(0x0b, 0, 0, -128, -1), byteArrayOf(11, 0, 0, 1, -128, 65),
            byteArrayOf(0xf, -15, 2, 1, -128), byteArrayOf(0xf, -16, -32, 1, 0, 65, -32, 65),
            byteArrayOf(0x0e, 0x30, 0x42, 0x0f, 0x4e, 0x00, -14), byteArrayOf(0x0c, 1, 2),
            byteArrayOf(0x18, 0, 0, 0x42), byteArrayOf(0x0b, 1), byteArrayOf(0x1f, -8),
        )
        oracle.compareStreams(valid + malformed, bytes)
        for (split in 1..4) for (cap in listOf(1, 2, 3, 5, 8)) {
            for (s in valid + malformed) oracle.encode(s, split, cap, CharsetCodingErrorAction.REPORT, emptyFirst = false)
            for (b in bytes) oracle.decode(b, split, cap, CharsetCodingErrorAction.REPORT, emptyFirst = false)
        }
    }

    @Test fun commandAndParameterOctetsMatchSource() {
        for (prefix in listOf(
            byteArrayOf(), byteArrayOf(1), byteArrayOf(8), byteArrayOf(11), byteArrayOf(11, 0),
            byteArrayOf(14), byteArrayOf(14, 65), byteArrayOf(0x18), byteArrayOf(0x1f), byteArrayOf(0x0f),
            byteArrayOf(0x0f, -16), byteArrayOf(0x0f, -15), byteArrayOf(0x0f, -24),
        )) for (b in 0..255) {
            val input = prefix + b.toByte() + byteArrayOf(0x41, 0x42, -128, -1, 0x20, 0x41)
            oracle.decode(input, input.size, 16, CharsetCodingErrorAction.REPORT)
            oracle.decode(input, 1, 2, CharsetCodingErrorAction.REPLACE, emptyFirst = false)
        }
    }

    @Test fun allUnicodeScalarsMatchSource() {
        for (start in 0..0x10ffff step 0x10000) {
            val text = buildString {
                for (cp in start until start + 0x10000) {
                    if (cp in 0xd800..0xdfff) continue
                    if (cp < 0x10000) append(cp.toChar()) else {
                        append(((cp ushr 10) + 0xd7c0).toChar())
                        append(((cp and 1023) + 0xdc00).toChar())
                    }
                }
            }
            oracle.encode(text, text.length, text.length * 3, CharsetCodingErrorAction.REPORT)
            val bytes = encoded(text)
            oracle.decode(bytes, bytes.size, text.length * 2, CharsetCodingErrorAction.REPORT)
        }
    }
}
