package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharsetScsuTest {
    @Test fun staticDynamicAndSupplementaryWindows() {
        val codec = CharsetICU.forNameICU("SCSU")
        for ((text, hex) in listOf(
            "A\tB C" to "4109422043",
            "漢字 あいうえお 한글" to "0f6f225b570020e5828486888a200fd55cae00",
            "京A京\n京 京" to "0f4eac00414eac000a4eac00204eac",
            "😀a😀😀" to "0be1ec80618080",
            "\udbff\udfffA" to "0fdbffdfffe041",
            "A𐀀B" to "410be0008042",
            "नमस्ते" to "14a8aeb8cda4c7",
            "한국어 日本語" to "0fd55cad6dc5b4002065e5672c8a9e",
        )) {
            val bytes = hex.hexToByteArray()
            assertContentEquals(bytes, codec.newEncoder().encode(text), text)
            assertEquals(text, codec.newDecoder().decode(bytes), text)
            val decoder = codec.newDecoder()
            val out = CharsetCharBuffer(CharArray(text.length + 2))
            bytes.forEachIndexed { index, b ->
                assertTrue(decoder.decode(BinaryBuffer(byteArrayOf(b)), out, flush = index == bytes.lastIndex).isUnderflow())
            }
            assertEquals(text, out.array.concatToString(0, out.position))
        }
    }

    @Test fun resetRestoresBothDirectionsOfTheCharset() {
        val codec = CharsetICU.forNameICU("SCSU")
        val decoder = codec.newDecoder()
        val out = CharsetCharBuffer(CharArray(4))
        val chooseCyrillic = BinaryBuffer(byteArrayOf(0x12, -128))
        assertTrue(decoder.decode(chooseCyrillic, out).isUnderflow())
        codec.newEncoder().reset()
        assertTrue(decoder.decode(BinaryBuffer(byteArrayOf(-128)), out, flush = true).isUnderflow())
        assertEquals("\u0400\u0080", out.array.concatToString(0, out.position))
    }
}
