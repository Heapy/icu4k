package io.github.heapy.icu4k.charset

import kotlin.test.Test

class CharsetIso2022EncoderOracleTest {
    private fun oracle(locale: String, version: Int): StreamingCodecOracle {
        val codec = CharsetIso2022(locale, version)
        return StreamingCodecOracle("ISO_2022,locale=$locale,version=$version", { codec.Decoder() }, { codec.Encoder() })
    }

    private fun check(locale: String, versions: IntRange, extra: List<String>) {
        val texts = listOf(
            "", "\r\nab", "A\u000eB\u000f\u001b", "\u0000\u0080", "éÀ£ß¥", "中文", "あAあ", "🍣", "A😀B",
            "X" + 0xd800.toChar(), 0xdc00.toChar().toString(), "A" + 0xd800.toChar() + "A", "αβγ", "한글",
        ) + extra
        for (v in versions) oracle(locale, v).compareStreams(texts, emptyList(), testFallback = true)
    }

    @Test fun japaneseChoiceOrderAndKana() = check("ja", 0..4, listOf(
        "日本語\n漢字", "¥‾\\~", "半角ｶﾀｶﾅ。", "｡ｱﾟ", "üɛ¥‾~", "仡丂α\u00a0", "中国안녕ｱéｱ",
        "日本\u001b日本", "ΑΩτά Ελληνικά", "￥〜～─—−", "＠＃￥％",
    ))

    @Test fun chinesePlanesAndLineReset() = check("zh", 0..2, listOf(
        "你好世界", "简体 繁體", "國語中國\r\n中國", "中文\u000f中文", "龜龟龍龙", "㐀㐁", "𠀀𠮷",
        "一丁丂丄丅七万丈三上", "丄中國丄", "龘𠀂",
    ))

    @Test fun koreanModeAndIbmSubstitution() = check("ko", 0..1, listOf(
        "가", "가나다", "한국어 테스트", "한A글", "원₩\\", "가\u001b가", "가😀나", "가\r\n가",
    ))

    @Test fun everyBmpUnitAndFallbackPolicy() {
        val text = CharArray(65536) { it.toChar() }.concatToString()
        for ((locale, last) in mapOf("ja" to 4, "zh" to 2, "ko" to 1)) {
            for (version in 0..last) {
                val codec = oracle(locale, version)
                for (fallback in listOf(false, true)) {
                    codec.encode(text, 4096, 32768, CharsetCodingErrorAction.REPLACE, fallback = fallback)
                }
            }
        }
    }
}
