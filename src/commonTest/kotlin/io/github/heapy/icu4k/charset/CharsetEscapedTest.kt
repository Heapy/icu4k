package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CharsetEscapedTest {
    private fun roundTrip(
        encoder: CharsetEncoderRuntime, decoder: CharsetDecoderRuntime, text: String, expected: String,
    ) {
        val chars = CharsetCharBuffer(text.toCharArray())
        val bytes = BinaryBuffer(ByteArray(64))
        assertEquals(CharsetCoderResult.UNDERFLOW, encoder.encode(chars, bytes, null, true))
        assertEquals(text.length, chars.position)
        assertEquals(expected, bytes.bytes.decodeToString(0, bytes.position))
        val decoded = CharsetCharBuffer(CharArray(64))
        for (i in 0 until bytes.position) {
            val chunk = BinaryBuffer(byteArrayOf(bytes.bytes[i]))
            assertEquals(CharsetCoderResult.UNDERFLOW, decoder.decode(chunk, decoded, null, i == bytes.position - 1))
            assertEquals(1, chunk.position)
        }
        assertEquals(text, decoded.array.concatToString(0, decoded.position))
    }

    @Test fun hzChangesModeOncePerRunAndEscapesTildes() {
        val hz = CharsetHZ()
        val encoder = hz.Encoder()
        val decoder = hz.Decoder()
        roundTrip(encoder, decoder, "中国", "~{VP9z")
        roundTrip(encoder, decoder, "A中国~B", "~}A~{VP9z~~~}B")
        roundTrip(encoder, decoder, "~~", "~~~~")
    }

    @Test fun hzRejectsAnEmptySegmentAcrossBuffersAndSharesTheFlagUntilReset() {
        val hz = CharsetHZ()
        val first = hz.Decoder()
        val second = hz.Decoder()
        val chars = CharsetCharBuffer(CharArray(5))
        fun shift(decoder: CharsetHZ.Decoder, value: String) =
            decoder.decode(BinaryBuffer(value.encodeToByteArray()), chars, null, false)
        assertTrue(shift(first, "~{").isUnderflow())
        val result = shift(second, "~}")
        assertTrue(result.isMalformed())
        assertEquals(1, result.length())
        assertEquals(2, second.invalidCharLength)
        assertEquals("~}", second.invalidCharBuffer.concatToString(0, 2))
        assertTrue(shift(first, "~{").isUnderflow())
        second.reset()
        assertTrue(shift(first, "~}~\nA").isUnderflow())
        assertEquals("A", chars.array.concatToString(0, chars.position))
    }

    @Test fun utf7AndImapUseDifferentShiftCharactersAndAlphabets() {
        for (imap in listOf(false, true)) {
            val encoder = CharsetUtf7Encoder(imap)
            val decoder = CharsetUtf7Decoder(imap)
            roundTrip(encoder, decoder, "台北", if (imap) "&U,BTFw-" else "+U/BTFw-")
            roundTrip(encoder, decoder, "A+&B", if (imap) "A+&-B" else "A+-&B")
            roundTrip(encoder, decoder, "😀", if (imap) "&2D3eAA-" else "+2D3eAA-")
        }
    }
}
