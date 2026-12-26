package io.github.heapy.icu4k.charset

import com.ibm.icu.text.UnicodeSet as ReferenceSet
import io.github.heapy.icu4k.text.UnicodeSet
import kotlin.test.Test
import kotlin.test.assertEquals

class CharsetHZOracleTest {
    private val hz = CharsetHZ()
    private val oracle = StreamingCodecOracle("HZ", { hz.Decoder() }, { hz.Encoder() })

    @Test fun shiftsEscapesErrorsAndSurrogatesMatchSource() {
        val high = 0xd800.toChar()
        val low = 0xdc00.toChar()
        val inputs = listOf(
            "", "~", "~~", "~\n", "A~\n~{VP9z~}B", "~{~}", "~{~~ ~}", "~{~{", "~}~}",
            "~}~{", "~{V", "~{V~", "~{!~", "~{~x", "~{~\n~}", "~xA", "~{~}~{!#~}",
            "~{\u0000!", "~{\u0000\u0000", "~{~\n~~!!~}", "~{VP~}ASCII",
        ).map { it.encodeToByteArray() } + listOf(
            byteArrayOf(126, -1), byteArrayOf(126, 123, -1, 0x21, 0x21),
            byteArrayOf(0x41, -128, 0x42), byteArrayOf(126, 123, 126, -128, 0x7d, 0x7e),
        )
        oracle.compareStreams(
            listOf("", "A", "A~", "A~~B", "中国", "A中国~B", "中ABC国", "Éá€", "\u0000~\u007f", "字~汉",
                "😀", "$high", "$low", "${high}A", "a${low}b", "😀a", "\u00ad\u034f\u200d", "\ue000中\uf8ff"),
            inputs, testFallback = true,
        )
    }

    @Test fun allBmpMappingsAndAllLeadTrailCombinationsMatchSource() {
        val input = CharArray(65536) { it.toChar() }.concatToString()
        for (fallback in listOf(false, true)) {
            oracle.encode(input, 65536, 4 * 65536, CharsetCodingErrorAction.REPLACE, fallback = fallback)
        }
        // Re-enter double-byte mode for each pair so malformed bytes cannot change the next case.
        for (lead in 0..255) for (trail in 0..255) {
            oracle.decode(byteArrayOf(126, 123, lead.toByte(), trail.toByte()), 4, 4, CharsetCodingErrorAction.REPORT)
        }
    }

    @Test fun repertoireMatchesSource() {
        val expected = ReferenceSet()
        oracle.reference.getUnicodeSet(expected, 0)
        val actual = UnicodeSet()
        hz.addUnicodeSet(actual)
        assertEquals(expected.rangeCount, actual.getRangeCount())
        for (i in 0 until expected.rangeCount) {
            assertEquals(expected.getRangeStart(i), actual.getRangeStart(i))
            assertEquals(expected.getRangeEnd(i), actual.getRangeEnd(i))
        }
        assertEquals(expected.strings().toList(), actual.strings().toList())
    }
}
