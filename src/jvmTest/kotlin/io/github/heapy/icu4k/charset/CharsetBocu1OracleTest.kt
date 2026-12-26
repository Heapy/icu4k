package io.github.heapy.icu4k.charset

import java.nio.CharBuffer
import kotlin.test.Test

class CharsetBocu1OracleTest {
    private val oracle = StreamingCodecOracle("BOCU-1", ::CharsetBocu1Decoder, ::CharsetBocu1Encoder)

    private fun encoded(text: String): ByteArray {
        val output = oracle.reference.newEncoder().encode(CharBuffer.wrap(text))
        return ByteArray(output.remaining()).also { output.get(it) }
    }

    @Test fun deltaWidthsScriptsControlsAndPendingSurrogatesMatchSource() {
        val hi = 0xd800.toChar()
        val lo = 0xdc00.toChar()
        val valid = listOf(
            "", "\u0000 abc\n", "\u007f\u0080\u007f", "漢字 あいうえお 한글", "ภาษาไทย", "عربى",
            "京A京\n京 京", "😀a😀😀", "a𐀀b", "􏿿\u0000􏿿", "􏿿a", "\ud7a3\ud7a4\ue000\uffff",
            "\u303f\u3040\u309f\u30a0\u4dff\u4e00\u9fa5\u9fa6\uabff\uac00", "क्‍ष   a",
        )
        val malformed = listOf("$hi", "$lo", "a$hi" + "A", "$hi$hi$lo", "a$hi", "$lo" + "A$lo")
        val bytes = valid.map { encoded(it) } + listOf(
            byteArrayOf(-1, -1, 0x50, 0x7f), byteArrayOf(-2, -1, -1, -1), byteArrayOf(0x21, 1, 1, 1),
            byteArrayOf(0x22, 0x20, 1), byteArrayOf(0x25, 1), byteArrayOf(-48, 0), byteArrayOf(-5, 1),
            byteArrayOf(-48, 0x20, 0x20), byteArrayOf(-48, 1, 0x50, 0x4f, 0x10, -1, 0x21),
        )
        oracle.compareStreams(valid + malformed, bytes)
        for (split in 1..4) for (cap in listOf(1, 2, 4, 8)) {
            for (s in valid + malformed) oracle.encode(s, split, cap, CharsetCodingErrorAction.REPORT, emptyFirst = false)
            for (b in bytes) oracle.decode(b, split, cap, CharsetCodingErrorAction.REPORT, emptyFirst = false)
        }
    }

    @Test fun everyUnicodeScalarFromTheInitialPivotAndBackMatchesSource() {
        for (start in 0..0x10ffff step 0x10000) {
            val text = buildString {
                for (cp in start until start + 0x10000) {
                    if (cp in 0xd800..0xdfff) continue
                    append('\n')
                    if (cp < 0x10000) append(cp.toChar()) else {
                        append(((cp ushr 10) + 0xd7c0).toChar())
                        append(((cp and 1023) + 0xdc00).toChar())
                    }
                    append('A')
                }
            }
            oracle.encode(text, text.length, text.length * 4, CharsetCodingErrorAction.REPORT)
            val bytes = encoded(text)
            oracle.decode(bytes, bytes.size, text.length, CharsetCodingErrorAction.REPORT)
        }
    }

    @Test fun everyLeadAndTrailPairMatchesSource() {
        for (lead in 0..255) for (trail in 0..255) {
            val input = byteArrayOf(lead.toByte(), trail.toByte(), 0x41, 0x42)
            oracle.decode(input, 4, 8, CharsetCodingErrorAction.REPORT)
            oracle.decode(input, 1, 2, CharsetCodingErrorAction.REPORT, emptyFirst = false)
        }
    }
}
