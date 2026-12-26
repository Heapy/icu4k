package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CharsetProviderTest {
    @Test fun lookupRoundTripsAndOptions() {
        val utf = CharsetICU.forNameICU("uTf_08")
        assertEquals("UTF-8", utf.name())
        assertTrue("windows-65001" in utf.aliases())
        assertTrue(utf.isRegistered())
        assertTrue(CharsetICU.forNameICU("X-UTF-8") in utf)
        val text = "こんにちは, мир 😀"
        assertContentEquals(text.encodeToByteArray(), utf.encode(text))
        assertEquals(text, utf.decode(text.encodeToByteArray()))
        assertContentEquals(byteArrayOf(0x25), CharsetICU.forNameICU("cp037").encode("\n"))
        assertContentEquals(byteArrayOf(0x15), CharsetICU.forNameICU("cp037,swaplfnl").encode("\n"))
        val sjis = CharsetICU.forNameICU("Shift_JIS")
        assertEquals("日本語", sjis.decode(sjis.encode("日本語")))
        assertNull(CharsetProviderICU().charsetForName("missing-icu4k-codec"))
        assertFailsWith<UnsupportedCharsetException> { CharsetICU.forNameICU("missing-icu4k-codec") }
    }

    @Test fun explicitCodecsReportErrorsAndConvenienceMethodsReplaceThem() {
        val ascii = CharsetICU.forNameICU("ASCII")
        val encoder = ascii.newEncoder()
        assertTrue(encoder.canEncode("abc"))
        assertFalse(encoder.canEncode('€'))
        assertTrue(assertFailsWith<CharsetCodingException> { encoder.encode("€") }.result.isUnmappable())
        assertContentEquals(byteArrayOf(26), ascii.encode("€"))
        assertContentEquals(byteArrayOf(63), encoder.replaceWith(byteArrayOf(63))
            .onUnmappableCharacter(CharsetCodingErrorAction.REPLACE).encode("€"))
        val utf = CharsetICU.forNameICU("UTF-8")
        val incomplete = byteArrayOf(-30, -126)
        val failure = assertFailsWith<CharsetCodingException> { utf.newDecoder().decode(incomplete) }
        assertTrue(failure.result.isMalformed())
        assertEquals(2, failure.result.length())
        assertEquals("\ufffd", utf.decode(incomplete))
    }

    @Test fun customAndStandardCallbacksSeeTheLiveStream() {
        val ascii = CharsetICU.forNameICU("US-ASCII")
        val encoder = CharsetICU.forNameICU("windows-1252").newEncoder()
        var count = 0
        encoder.setFromUCallback(CharsetCoderResult.unmappableForLength(1),
            { current, ctx, _, output, _, chars, size, cp, error ->
                assertSame(encoder, current)
                assertEquals("context", ctx)
                assertEquals(1, size)
                assertEquals('漢', chars[0])
                assertEquals(0x6f22, cp)
                assertTrue(error.isUnmappable())
                output.writeByte(33)
                count++
                CharsetCoderResult.UNDERFLOW
            }, "context")
        assertEquals("a!b", encoder.encode("a漢b").decodeToString())
        assertEquals(1, count)
        val decoder = ascii.newDecoder()
        decoder.setToUCallback(CharsetCoderResult.malformedForLength(1), CharsetCallback.TO_U_CALLBACK_ESCAPE, "C")
        assertEquals("a\\xFFb", decoder.decode(byteArrayOf(97, -1, 98)))
    }

    @Test fun incrementalInputAndOffsets() {
        val decoder = CharsetICU.forNameICU("UTF-8").newDecoder()
        val out = CharsetCharBuffer(CharArray(3))
        val first = BinaryBuffer(byteArrayOf(65, -16, -97))
        val second = BinaryBuffer(byteArrayOf(-104, -128))
        val offsets = CharsetIntBuffer(IntArray(3))
        assertTrue(decoder.decode(first, out, offsets).isUnderflow())
        assertEquals(3, first.position)
        assertEquals(1, out.position)
        assertTrue(decoder.decode(second, out, offsets, flush = true).isUnderflow())
        assertEquals("A😀", out.array.concatToString())
        val ascii = CharsetICU.forNameICU("ASCII")
        val cursor = CharsetIntBuffer(IntArray(2))
        val encoded = BinaryBuffer(ByteArray(2))
        val input = CharsetCharBuffer(charArrayOf('A', 'B'))
        assertTrue(ascii.newEncoder().encode(input, encoded, cursor, flush = true).isUnderflow())
        assertContentEquals(byteArrayOf(65, 66), encoded.bytes)
        assertEquals(0, offsets.position) // ICU UTF-8 does not emit offsets for ordinary input.
        assertEquals(2, cursor.position)
        assertContentEquals(intArrayOf(0, 1), cursor.array)
    }

    @Test fun repertoireIsReplacedAndOptionsAreValidated() {
        val actual = UnicodeSet().add(0x10000)
        CharsetICU.forNameICU("latin1").getUnicodeSet(actual)
        assertEquals(256, actual.size())
        assertFalse(actual.contains(0x10000))
        assertFailsWith<IllegalArgumentException> { CharsetICU.forNameICU("UTF-8").getUnicodeSet(actual, 1) }
        assertEquals(256, actual.size())
        assertEquals(84, CharsetEncoderICU.getMaxBytesForString(11, 4))
    }
}
