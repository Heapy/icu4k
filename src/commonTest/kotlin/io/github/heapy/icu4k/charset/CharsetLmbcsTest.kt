package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharsetLmbcsTest {
    @Test fun asciiControlsUnicodeGroupsAndZeroEscapes() {
        val cs = CharsetICU.forNameICU("LMBCS-1")
        for ((text, hex) in listOf(
            "A\tB C" to "4109422043",
            "\u0001\u001b\u0080" to "0f210f3b0f80",
            "😀a😀😀" to "14d83d14f6de6114d83d14f6de14d83d14f6de",
            "A𐀀B" to "4114f6d814f6dc42",
            "नमस्ते" to "14092814092e14093814094d140924140947",
        )) {
            val encoded = hex.hexToByteArray()
            assertContentEquals(encoded, cs.encode(text))
            assertEquals(text, cs.decode(encoded))
            val d = cs.newDecoder()
            val out = CharsetCharBuffer(CharArray(text.length))
            for (b in encoded) assertTrue(d.decode(BinaryBuffer(byteArrayOf(b)), out).isUnderflow())
            assertTrue(d.flush(out).isUnderflow())
            assertEquals(text, out.array.concatToString())
        }
    }

    @Test fun optimizationGroupSuppressesPrefixAndLocaleResolvesAmbiguity() {
        val lm = CharsetLmbcs(1, "en")
        val src = CharsetCharBuffer("漢".toCharArray())
        val dst = BinaryBuffer(ByteArray(3))
        assertTrue(lm.Encoder().encode(src, dst, null, true).isUnderflow())
        assertContentEquals("108abf".hexToByteArray(), dst.bytes)
        assertContentEquals("8abf".hexToByteArray(), CharsetICU.forNameICU("LMBCS-16").encode("漢"))
        assertEquals(16, CharsetLmbcs.groupForLocale("ja"))
        assertEquals(18, CharsetLmbcs.groupForLocale("zhTW"))
        assertEquals(1, CharsetLmbcs.groupForLocale("zh"))
        assertEquals(1, CharsetLmbcs.groupForLocale("ja_JP"))
    }
}
