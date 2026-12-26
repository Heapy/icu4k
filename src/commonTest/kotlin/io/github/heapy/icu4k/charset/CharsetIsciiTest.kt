package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharsetIsciiTest {
    @Test fun scriptChangesAndContextSurviveSingleByteBuffers() {
        val codec = CharsetICU.forNameICU("ISCII,version=0")
        for ((text, hex) in listOf(
            "हिन्दी" to "ef42d8dbc6e8c4dc",
            "क्‍ष क्‌ष" to "ef42b3e8e9d620b3e8e8d6",
            "कक\nकक" to "ef42b3b30aef42b3b3",
            "अঅਅઅଅஅఅಅഅ" to "ef42a4ef43a4ef4ba4ef4aa4ef47a4ef44a4ef45a4ef48a4ef49a4",
            "ਕੱਕ" to "ef4bb3b3e8b3",
            "ॐ" to "ef42a1e9",
            "বাংলা" to "ef43cadaa2d1da",
            "தமிழ்" to "ef44c2ccdbd3e8",
            "తెలుగు" to "ef45c2e0d1ddb5dd",
            "ಕನ್ನಡ" to "ef48b3c6e8c6bf",
            "മലയാളം" to "ef49ccd1cddad2a2",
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

    @Test fun contextualNuktaAndDandaAndNewlineReset() {
        val codec = CharsetICU.forNameICU("x-ISCII91")
        assertEquals("क़ज़ड़", codec.decode(codec.encode("क़ज़ड़")))
        assertEquals("॥।", codec.decode("eaeaea".hexToByteArray()))
        assertEquals("ੱਕ", codec.decode("ef4bb3e8b3".hexToByteArray()))
        assertEquals("క\nक", codec.decode("ef45b30ab3".hexToByteArray()))
    }
}
