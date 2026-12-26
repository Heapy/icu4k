package io.github.heapy.icu4k.charset

import kotlin.test.Test

class CharsetIso2022DecoderOracleTest {
    private fun oracle(locale: String, version: Int): StreamingCodecOracle {
        val codec = CharsetIso2022(locale, version)
        return StreamingCodecOracle("ISO_2022,locale=$locale,version=$version", { codec.Decoder() }, { error("decode only") })
    }

    private fun check(locale: String, versions: IntRange, extra: List<String>) {
        val samples = listOf(
            "", "41", "41420d0a43", "00ff807fa1df", "0e0f", "0e21210f", "0e210a41210f", "0f41",
            "1b", "1b24", "1b2428", "1b2842", "1b28421b284241", "1b2342", "1b4e", "1b4f",
            "411b2429430e21210f414243", "1b2429430e30210f41", "1b2429410e56500f", "1b244224220a41",
        ) + extra
        for (version in versions) oracle(locale, version).compareStreams(emptyList(), samples.map { it.hexToByteArray() })
    }

    @Test fun japaneseDesignationsAndSingleShifts() = check("ja", 0..4, listOf(
        "1b284a5c7e0a5c7e", "1b2849215f", "1b2442242224241b2842", "1b244224", "1b244220ff41210f",
        "1b2442241b284241", "1b2428443021", "1b2428433021", "1b24415650", "1b26401b24423021",
        "1b2e411b4e211b4e7e", "1b2e461b4e6121", "1b24421b24422422", "0e21220f41", "0ea1df0f",
    ))

    @Test fun chinesePlanesAndEmptySegments() = check("zh", 0..2, listOf(
        "1b2429410e212121220f41", "1b2429410e0f", "1b2429410e1b24294721210f", "1b2429410e212021210f",
        "1b2429450e30210f", "1b2429470e44210f", "1b242a481b4e212141", "1b242b491b4f212141",
        "1b242b4d1b4f2121", "1b2429410e56500a5650", "1b2429410e561b28420f",
    ))

    @Test fun koreanShiftsAndIbmTable() = check("ko", 0..1, listOf(
        "1b2429430e302130220f", "0e30210f0e30210f", "1b2429430e41200f", "0e301b24294330210f",
        "1b2429430e30210a30210f", "1b2429430e3021", "1b2429430e30",
    ))

    @Test fun everyEscapePrefixAndNextByte() {
        val prefixes = listOf("", "(", "$", "%", ".", "&", "$(", "$)", "$*", "$+", "%/")
        for ((locale, last) in mapOf("ja" to 4, "zh" to 2, "ko" to 1)) {
            for (version in 0..last) {
                val codec = oracle(locale, version)
                for (prefix in prefixes) {
                    val bytes = ("\u001b" + prefix).encodeToByteArray()
                    for (b in 0..255) {
                        codec.decode(bytes + b.toByte(), 16, 8, CharsetCodingErrorAction.REPORT, emptyFirst = false)
                    }
                }
            }
        }
    }

    @Test fun doubleByteTablesAndMalformedTrails() {
        for ((locale, designations) in mapOf(
            "ja" to listOf("1b2442", "1b242844", "1b2441", "1b242843"),
            "zh" to listOf("1b2429410e", "1b2429450e", "1b2429470e", "1b242a481b4e", "1b242b491b4f"),
            "ko" to listOf("1b2429430e"),
        )) {
            val codec = oracle(locale, when (locale) { "ja" -> 2; "zh" -> 1; else -> 0 })
            for (hex in designations) {
                val prefix = hex.hexToByteArray()
                for (lead in 0x20..0x7f) for (trail in 0x20..0x7f) {
                    val bytes = prefix + byteArrayOf(lead.toByte(), trail.toByte())
                    codec.decode(bytes, 16, 4, CharsetCodingErrorAction.REPORT, withOffsets = false, emptyFirst = false)
                }
            }
        }
    }
}
