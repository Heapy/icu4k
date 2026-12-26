// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2008-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.util.BinaryBuffer

/** HZ-GB-2312 uses the GBK table, restricted to the HZ double-byte range. */
internal class CharsetHZ {
    private val gb = MBCSConverterData.load("windows-936-2000")

    // ICU4J stores the empty-segment flag on the charset, across decoders.
    private var emptySegment = false

    fun addUnicodeSet(target: UnicodeSet, fallback: Boolean = false) {
        target.add(0, 0x7f)
        gb.sharedData.mbcs.addFilteredUnicodeSet(target, fallback, MBCSFilter.HZ)
    }

    inner class Decoder : CharsetDecoderRuntime(4) {
        private val decoder = CharsetMBCSDecoder(gb)
        private val pair = BinaryBuffer(ByteArray(2))
        private var doubleByte = false

        override fun reset() {
            super.reset()
            decoder.reset()
            doubleByte = false
            emptySegment = false
        }

        override fun decodeLoop(
            source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            while (source.remaining > 0) {
                if (!target.hasRemaining()) return CharsetCoderResult.OVERFLOW
                val b = source.readUnsignedByte()
                if (mode == TILDE) {
                    mode = 0
                    when (b) {
                        10 -> continue
                        TILDE -> {
                            offsets?.put(source.position - 2)
                            target.put('~')
                        }
                        OPEN, CLOSE -> {
                            doubleByte = b == OPEN
                            if (emptySegment) return badEscape(b)
                            emptySegment = true
                        }
                        else -> {
                            val startsCharacter = if (doubleByte) b in 0x21..0x7e else b <= 0x7f
                            if (startsCharacter) source.position--
                            return badEscape(if (startsCharacter) null else b)
                        }
                    }
                    continue
                }
                if (b == TILDE && toUnicodeStatus == 0) {
                    mode = TILDE
                    continue
                }
                emptySegment = false
                val value: Int
                var invalid = b
                if (doubleByte) {
                    if (toUnicodeStatus == 0) {
                        toUnicodeStatus = b or 0x100
                        continue
                    }
                    val lead = toUnicodeStatus and 255
                    value = when {
                        b !in 0x21..0x7e -> {
                            invalid = 0x10000 or (lead shl 8) or b
                            0xffff
                        }
                        lead !in 0x21..0x7d -> {
                            source.position--
                            invalid = lead
                            0xffff
                        }
                        else -> {
                            invalid = (lead shl 8) or b
                            pair.bytes[0] = (lead + 0x80).toByte()
                            pair.bytes[1] = (b + 0x80).toByte()
                            decoder.simpleGetNextUChar(pair, isFallbackUsed())
                        }
                    }
                    toUnicodeStatus = 0
                } else {
                    value = if (b <= 0x7f) b else 0xffff
                }
                if (value >= 0xfffe) {
                    toULength = if (invalid > 255) 2 else 1
                    if (toULength == 2) toUBytesArray[toUBytesBegin] = (invalid ushr 8).toByte()
                    toUBytesArray[toUBytesBegin + toULength - 1] = invalid.toByte()
                    return if (value == 0xfffe) CharsetCoderResult.unmappableForLength(toULength)
                    else CharsetCoderResult.malformedForLength(toULength)
                }
                offsets?.put(source.position - if (doubleByte) 2 else 1)
                target.put(value.toChar())
            }
            return CharsetCoderResult.UNDERFLOW
        }

        private fun badEscape(second: Int?): CharsetCoderResult {
            emptySegment = false
            toUBytesArray[0] = TILDE.toByte()
            if (second != null) toUBytesArray[1] = second.toByte()
            toULength = if (second == null) 1 else 2
            return CharsetCoderResult.malformedForLength(1)
        }
    }

    inner class Encoder : CharsetEncoderRuntime(4, byteArrayOf(0x1a)) {
        private val encoder = CharsetMBCSEncoder(gb)
        private var escaped = false
        private var doubleByte = false

        override fun reset() {
            super.reset()
            encoder.reset()
            escaped = false
            doubleByte = false
        }

        override fun encodeLoop(
            source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
        ): CharsetCoderResult {
            if (!source.hasRemaining()) return CharsetCoderResult.UNDERFLOW
            if (target.remaining == 0) return CharsetCoderResult.OVERFLOW
            if (fromUChar32 != 0) return surrogate(source, fromUChar32.toChar())
            val converted = IntArray(1)
            fun emit(b: Int) {
                if (target.remaining > 0) {
                    target.putCharsetByte(b.toByte())
                    offsets?.put(source.position - 1)
                } else {
                    // A partial final character is queued without changing the loop result.
                    errorBuffer[errorBufferLength++] = b.toByte()
                }
            }
            while (source.hasRemaining()) {
                if (target.remaining == 0) return CharsetCoderResult.OVERFLOW
                val c = source.get().code
                val value = when {
                    c == TILDE -> {
                        emit(TILDE)
                        emit(TILDE)
                        continue
                    }
                    c <= 0x7f -> c
                    encoder.fromUChar32(c, converted, isFallbackUsed()) == 2 &&
                        converted[0] in 0xa1a1..0xfdfe && (converted[0] and 255) in 0xa1..0xfe ->
                        converted[0] - 0x8080
                    c in 0xd800..0xdfff -> return surrogate(source, c.toChar())
                    else -> {
                        fromUChar32 = c
                        return CharsetCoderResult.unmappableForLength(1)
                    }
                }
                val previous = doubleByte
                doubleByte = value > 255
                if (!escaped || previous != doubleByte) {
                    emit(TILDE)
                    emit(if (doubleByte) OPEN else CLOSE)
                    escaped = true
                }
                if (doubleByte) emit(value ushr 8)
                emit(value)
            }
            return CharsetCoderResult.UNDERFLOW
        }

        private fun surrogate(source: CharsetCharBuffer, lead: Char) =
            handleSurrogates(source, lead) ?: CharsetCoderResult.unmappableForLength(2)
    }

    private companion object {
        const val TILDE = 0x7e
        const val OPEN = 0x7b
        const val CLOSE = 0x7d
    }
}
