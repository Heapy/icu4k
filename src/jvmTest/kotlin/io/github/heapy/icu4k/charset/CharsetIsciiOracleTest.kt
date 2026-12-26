package io.github.heapy.icu4k.charset

import kotlin.test.Test

class CharsetIsciiOracleTest {
    private fun oracle(version: Int): StreamingCodecOracle {
        val codec = CharsetIscii(version)
        return StreamingCodecOracle("ISCII,version=$version", { codec.Decoder() }, { codec.Encoder() })
    }

    @Test fun allIndicScriptsContextMarkersAndErrorActionsMatchSource() {
        val samples = listOf(
            "", "\r\nA\nB", "\u0000\u00a0", "हिन्दी", "क्‍ष क्‌ष", "क़ज़ड़", "।॥", "अऄॐ",
            "বাংলা", "ਪੰਜਾਬੀ", "ક્ક", "ଓଡ଼ିଆ", "தமிழ்", "తెలుగు", "ಕನ್ನಡ", "മലയാളം",
            "कक\nकक", "\u0a71\u0a15\u0a70", "\u0a5c\u0a4d\u0a39", "\u0a71\u0a59", "\u0c31",
            "अঅਅઅଅஅఅಅഅ", "\u200dA\u200c", "॒॰", "😀", "A" + 0xd800.toChar(), 0xdc00.toChar().toString(),
        )
        val input = listOf(
            "", "41", "ef", "f0", "d9", "ef40", "ef41", "ef42b3", "ef4b", "ef4bb3e8b3", "ef4bc0e9",
            "ef4bb3a2", "ef4bb3e841", "ef4bb3e8c0e941", "ef4bb3e9", "ef4bb3e8e9", "ef4bb3e8e8", "a4e0",
            "d9e8", "d941", "eaea", "f0b8f0bf", "b3f0b8", "f0a1f0b841", "ef45cff0bf", "ef45b30ab3",
            "ef4341ef44d9e8ef41", "e8e9e9", "ef4bc0e9e8b3a2", "e0b3e9eab3eaea", "ff00feef0001",
        ).map { it.hexToByteArray() }
        for (v in listOf(0, 2, 6)) oracle(v).compareStreams(samples, input)
    }

    @Test fun allBytePairsInEveryDefaultScriptMatchSource() {
        for (version in 0..8) {
            val codec = oracle(version)
            for (first in 0..255) for (second in 0..255) {
                val pair = byteArrayOf(first.toByte(), second.toByte())
                codec.decode(pair, 2, 8, CharsetCodingErrorAction.REPORT, emptyFirst = false)
            }
        }
    }

    @Test fun allBmpUnitsAndEveryScriptSwitchMatchSource() {
        val units = CharArray(65536) { it.toChar() }.concatToString()
        for (version in 0..8) {
            val codec = oracle(version)
            codec.encode(units, units.length, units.length * 4, CharsetCodingErrorAction.REPLACE)
            for (script in 0x40..0x4b) {
                val input = byteArrayOf(-17, script.toByte()) + ByteArray(256) { it.toByte() }
                codec.decode(input, 3, 5, CharsetCodingErrorAction.REPLACE)
            }
        }
    }
}
