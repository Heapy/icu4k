package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.charset.CharsetICU
import io.github.heapy.icu4k.util.BinaryBuffer
import io.github.heapy.icu4k.util.ICUUncheckedIOException
import kotlin.test.*

class CharsetDetectorTest {
    private class Input(
        val bytes: ByteArray, val chunk: Int = 1, val failReset: Boolean = false,
    ) : CharsetInput {
        var position = 0
        var marked = -1
        var resets = 0
        var closes = 0
        var maxPosition = 0
        override fun mark(readLimit: Int) { marked = readLimit }
        override fun reset() {
            if (failReset) throw ICUUncheckedIOException("Cannot reset")
            position = 0
            resets++
        }
        override fun read(destination: ByteArray, offset: Int, length: Int): Int {
            check(closes == 0)
            if (position == bytes.size) return -1
            val count = minOf(chunk, length, bytes.size - position)
            bytes.copyInto(destination, offset, position, position + count)
            position += count
            maxPosition = maxOf(maxPosition, position)
            return count
        }
        override fun close() { closes++ }
    }

    private val sample = "いろはにほへと Молоко 😀"

    @Test fun arrayMatchesKeepTheirOwnBytesAndMetadata() {
        val bytes = sample.encodeToByteArray()
        val detector = CharsetDetector()
        val match = assertNotNull(detector.setDeclaredEncoding("IBM420").setText(bytes).detect())
        assertEquals("UTF-8", match.getName())
        assertEquals(100, match.getConfidence())
        assertNull(match.getLanguage())
        assertEquals(sample, match.getString(1))
        assertEquals(sample, match.getReader()!!.use { it.readText() })
        assertEquals(sample, detector.getString(bytes))
        detector.setText(byteArrayOf())
        assertEquals(sample, match.getString())
        bytes[bytes.lastIndex] = 0x81.toByte()
        assertTrue(match.getString().endsWith("😁"))
        assertEquals(28, CharsetDetector.getAllDetectableCharsets().size)
        for (name in detector.getDetectableCharsets()) detector.setDetectableCharset(name, false)
        assertNull(detector.detect())
        assertNull(detector.getString(bytes, "UTF-8"))
        assertFalse(detector.enableInputFilter(true))
        assertTrue(detector.inputFilterEnabled())
        assertTrue(detector.enableInputFilter(false))
        assertFailsWith<IllegalArgumentException> { detector.setDetectableCharset("unknown", true) }
    }

    @Test fun streamRewindsSampleAndReadsPastIt() {
        val text = sample.repeat(500)
        val input = Input(text.encodeToByteArray(), 7)
        val match = assertNotNull(CharsetDetector().setText(input).detect())
        assertEquals(8000, input.marked)
        assertEquals(8000, input.maxPosition)
        assertEquals(0, input.position)
        assertEquals(1, input.resets)
        val reader = assertNotNull(match.getReader())
        val result = buildString {
            while (true) {
                val c = reader.read()
                if (c < 0) break
                append(c.toChar())
            }
        }
        assertEquals(text, result)
        assertEquals(-1, reader.read())
        assertEquals(0, reader.read(CharArray(0)))
        assertEquals(2, input.resets)
        assertEquals(0, input.closes)
        reader.close()
        reader.close()
        assertEquals(1, input.closes)
        assertFailsWith<ICUUncheckedIOException> { reader.read() }
    }

    @Test fun lengthLimitAndReadFailureDoNotLeaveAStreamAttachedToArrayInput() {
        val detector = CharsetDetector()
        val bytes = sample.encodeToByteArray()
        for (limit in listOf(-1, 0, 1, 2, sample.length - 1, sample.length, sample.length + 10)) {
            val input = Input(bytes)
            val match = assertNotNull(detector.setText(input).detect())
            assertEquals(if (limit > 0) sample.take(limit) else sample, match.getString(limit))
            assertEquals(1, input.closes)
        }
        assertNull(detector.getReader(Input(bytes, failReset = true)))
        assertEquals(sample, detector.getString(bytes))
        val buffer = BinaryBuffer(byteArrayOf(127) + bytes + byteArrayOf(1), isReadOnly = true)
        buffer.position = 1
        buffer.limit--
        assertEquals(sample, detector.getReader(buffer)!!.use { it.readText() })
        assertEquals(1, buffer.position)
    }

    @Test fun shortReadsPreserveDecoderStateAndCallerArrayBounds() {
        for ((encoding, text) in listOf(
            "UTF-8" to sample, "UTF-16LE" to sample, "UTF-32BE" to sample,
            "ISO-2022-JP" to "あいうえお", "ISO-2022-CN" to "中文", "ISO-2022-KR" to "한국어",
            "Shift_JIS" to "あいうえお", "GB18030" to "你好😀", "IBM424_rtl" to "שלום",
        )) {
            val bytes = CharsetICU.forNameICU(encoding.removeSuffix("_rtl")).encode(text)
            val match = CharsetMatch(CharsetCandidate(encoding, 40, null), null, Input(bytes))
            val reader = assertNotNull(match.getReader())
            val buf = CharArray(3) { '*' }
            val decoded = buildString {
                while (reader.read(buf, 1, 1) > 0) {
                    assertEquals('*', buf[0])
                    assertEquals('*', buf[2])
                    append(buf[1])
                }
            }
            assertEquals(text, decoded, encoding)
            reader.close()
        }
    }
}
