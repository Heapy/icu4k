@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.text

import com.ibm.icu.text.CharsetDetector as Reference
import io.github.heapy.icu4k.charset.CharsetICU
import io.github.heapy.icu4k.util.BinaryBuffer
import java.io.ByteArrayInputStream
import kotlin.random.Random
import kotlin.test.*

class CharsetDetectorOracleTest {
    @Test fun allConfigurationAndRankingControlsMatchSource() {
        val expected = Reference()
        val actual = CharsetDetector()
        val names = Reference.getAllDetectableCharsets()
        assertContentEquals(names, CharsetDetector.getAllDetectableCharsets())
        val random = Random(21)
        repeat(150) { index ->
            val bytes = random.nextBytes(random.nextInt(50, 900))
            val filter = index % 2 == 0
            assertEquals(expected.enableInputFilter(filter), actual.enableInputFilter(filter))
            val name = names.random(random)
            val enabled = random.nextBoolean()
            expected.setDetectableCharset(name, enabled)
            actual.setDetectableCharset(name, enabled)
            assertContentEquals(expected.detectableCharsets, actual.getDetectableCharsets())
            if (index % 3 == 0) {
                expected.setText(ByteArrayInputStream(bytes))
                actual.setText(BinaryBuffer(bytes))
            } else {
                expected.setText(bytes)
                actual.setText(bytes)
            }
            val left = expected.detectAll()
            val right = actual.detectAll()
            assertEquals(left.map { Triple(it.name, it.confidence, it.language) },
                right.map { Triple(it.getName(), it.getConfidence(), it.getLanguage()) })
            for (i in 1 until left.size) {
                assertEquals(left[i - 1].compareTo(left[i]), right[i - 1].compareTo(right[i]))
            }
            assertEquals(expected.detect()?.name, actual.detect()?.getName())
        }
    }

    @Test fun completeTextAndStreamDecodingForRecognizedInputs() {
        for ((encoding, phrase) in listOf(
            "UTF-8" to "こんにちは Всем привет 😀",
            "UTF-16LE" to "Привет Hello",
            "UTF-16BE" to "Привет Hello",
            "UTF-32BE" to "Hello 𐀀",
            "UTF-32LE" to "Hello 𐀀",
            "ISO-2022-JP" to "東京都から東京へ行きます",
            "Shift_JIS" to "東京都から東京へ行きます",
            "Big5" to "中文是我們的語言",
            "GB18030" to "欢迎来到中国",
            "EUC-JP" to "東京都から東京へ行きます",
            "EUC-KR" to "한국어 테스트입니다",
            "ISO-8859-1" to "La France est un pays situé en Europe occidentale. ",
            "windows-1251" to "Это простой текст для определения кодировки. ",
        )) {
            val text = phrase.repeat(1000)
            val bytes = CharsetICU.forNameICU(encoding).encode(text)
            val expected = Reference()
            val actual = CharsetDetector()
            assertEquals(expected.getString(bytes, encoding), actual.getString(bytes, encoding), encoding)
            val sourceMatch = expected.setText(bytes).detect()
            val match = assertNotNull(actual.setText(bytes).detect())
            assertEquals(sourceMatch.name, match.getName())
            assertEquals(sourceMatch.getString(1), match.getString(1), encoding)
            assertEquals(sourceMatch.reader.use { it.readText() }, match.getReader()!!.use { it.readText() }, encoding)
            val stream = ByteArrayInputStream(bytes)
            val reader = expected.getReader(stream, encoding)
            assertEquals(reader.use { it.readText() }, actual.getReader(BinaryBuffer(bytes), encoding)!!.use { it.readText() }, encoding)
            assertEquals(expected.setText(ByteArrayInputStream(bytes)).detect().string,
                actual.setText(BinaryBuffer(bytes)).detect()!!.getString(), encoding)
        }
    }
}
