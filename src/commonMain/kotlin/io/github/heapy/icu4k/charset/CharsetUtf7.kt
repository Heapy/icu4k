// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2011, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer

private const val DIRECT = 0x01000000
private const val PLUS = 43
private const val AMPERSAND = 38
private const val MINUS = 45
private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

private fun legal(c: Int, imap: Boolean): Boolean = if (imap) c in 32..126
else (c in 32..125 && c != 92) || c == 9 || c == 10 || c == 13

private fun digit(c: Int, imap: Boolean): Int = when (c) {
    in 65..90 -> c - 65
    in 97..122 -> c - 97 + 26
    in 48..57 -> c - 48 + 52
    PLUS -> 62
    47 -> if (imap) -1 else 63
    44 -> if (imap) 63 else -1
    MINUS -> -2
    else -> if (legal(c, false)) -1 else -3
}

internal class CharsetUtf7Decoder(private val imap: Boolean) : CharsetDecoderRuntime(5) {
    private val shift = if (imap) AMPERSAND else PLUS
    init { reset() }

    override fun reset() {
        super.reset()
        toUnicodeStatus = DIRECT
    }

    override fun decodeLoop(
        source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
    ): CharsetCoderResult {
        var direct = toUnicodeStatus and DIRECT != 0
        var counter = (toUnicodeStatus ushr 16).toByte().toInt()
        var bits = toUnicodeStatus and 0xffff
        var pending = toULength
        var index = if (pending == 0) 0 else -1
        var next = 0
        // ICU4J counts re-read terminators towards the reported error length.
        var consumed = source.position
        var result = CharsetCoderResult.UNDERFLOW

        modeLoop@ while (true) {
            if (direct) {
                pending = 0
                while (source.remaining > 0) {
                    val b = source.readUnsignedByte()
                    consumed++
                    when {
                        !legal(b, imap) -> {
                            toUBytesArray[0] = b.toByte()
                            pending = 1
                            result = CharsetCoderResult.malformedForLength(consumed)
                            break
                        }
                        b == shift -> {
                            next = ++index
                            direct = false
                            bits = 0
                            counter = -1
                            continue@modeLoop
                        }
                        target.hasRemaining() -> {
                            target.put(b.toChar())
                            offsets?.put(index++)
                        }
                        else -> {
                            charErrorBufferArray[charErrorBufferLength++] = b.toChar()
                            result = CharsetCoderResult.OVERFLOW
                            break
                        }
                    }
                }
                if (source.remaining > 0 && !target.hasRemaining()) result = CharsetCoderResult.OVERFLOW
                break
            }

            while (source.remaining > 0) {
                if (!target.hasRemaining()) {
                    result = CharsetCoderResult.OVERFLOW
                    break
                }
                val b = source.readUnsignedByte()
                consumed++
                toUBytesArray[pending++] = b.toByte()
                val value = digit(b, imap)
                if ((!imap && (value == -1 || value == -3)) || (imap && b > 0x7e)) {
                    direct = true
                    when {
                        counter == -1 -> {
                            source.position--
                            toUBytesArray[0] = PLUS.toByte()
                            pending = 1
                        }
                        bits != 0 -> {
                            source.position--
                            pending--
                        }
                        value != -3 -> {
                            source.position--
                            index = next - 1
                            continue@modeLoop
                        }
                    }
                    result = CharsetCoderResult.malformedForLength(consumed)
                    break
                }
                if (value >= 0) {
                    when (counter) {
                        -1, 0 -> {
                            bits = value
                            counter = 1
                        }
                        1, 3, 4, 6 -> {
                            bits = ((bits shl 6) or value) and 0xffff
                            counter++
                        }
                        2, 5, 7 -> {
                            val left = when (counter) { 2 -> 2; 5 -> 4; else -> 0 }
                            val c = ((bits shl (6 - left)) or (value ushr left)).toChar()
                            if (imap && legal(c.code, true)) {
                                direct = true
                                result = CharsetCoderResult.malformedForLength(consumed)
                                break@modeLoop
                            }
                            target.put(c)
                            if (offsets != null) {
                                offsets.put(index)
                                index = if (left == 0) next else next - 1
                            }
                            pending = if (left == 0) 0 else 1
                            if (pending != 0) toUBytesArray[0] = b.toByte()
                            bits = value and ((1 shl left) - 1)
                            counter = (counter + 1) and 7
                        }
                    }
                } else if (value == -2) {
                    direct = true
                    if (counter == -1) {
                        target.put(shift.toChar())
                        offsets?.put(index - 1)
                    } else if (bits != 0 || (imap && counter != 0 && counter != 3 && counter != 6)) {
                        result = CharsetCoderResult.malformedForLength(consumed)
                        break
                    }
                    index = next
                    continue@modeLoop
                } else {
                    if (counter == -1) {
                        toUBytesArray[0] = AMPERSAND.toByte()
                        toUBytesArray[1] = b.toByte()
                        pending = 2
                    }
                    direct = true
                    result = CharsetCoderResult.malformedForLength(consumed)
                    break
                }
            }
            break
        }
        if (!result.isError() && flush && source.remaining == 0) {
            if (imap && !direct && pending == 0) {
                if (counter == -1) {
                    toUBytesArray[0] = AMPERSAND.toByte()
                    pending = 1
                }
                direct = true
                result = CharsetCoderResult.malformedForLength(index)
            } else if (!imap && bits == 0 && !result.isOverflow()) {
                pending = 0
            }
        }
        toUnicodeStatus = (if (direct) DIRECT else 0) or ((counter and 255) shl 16) or bits
        toULength = pending
        return result
    }
}

internal class CharsetUtf7Encoder(private val imap: Boolean) : CharsetEncoderRuntime(5, byteArrayOf(63)) {
    private val shift = if (imap) AMPERSAND else PLUS
    init { reset() }

    override fun reset() {
        super.reset()
        fromUnicodeStatus = DIRECT
    }

    private fun directAscii(c: Int, restricted: Boolean): Boolean {
        if (imap) return legal(c, true)
        if (!restricted) return legal(c, false) && c != PLUS
        return c in 65..90 || c in 97..122 || c in 48..57 || c in 39..41 ||
            c in 44..47 || c == 58 || c == 63 || c == 32 || c == 9 || c == 10 || c == 13
    }

    private fun symbol(value: Int): Byte = if (imap && value >= 63) 44 else ALPHABET[value].code.toByte()

    override fun encodeLoop(
        source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
    ): CharsetCoderResult {
        val status = fromUnicodeStatus
        val version = status and 0xf0000000.toInt()
        val restricted = status >= 0x10000000
        var direct = status and DIRECT != 0
        var counter = (status ushr 16).toByte().toInt()
        var bits = status.toByte().toInt() and 0xffff
        var index = 0
        var result = CharsetCoderResult.UNDERFLOW

        fun emit(b: Byte, offset: Int) {
            if (target.remaining > 0) {
                target.putCharsetByte(b)
                offsets?.put(offset)
            } else {
                errorBuffer[errorBufferLength++] = b
                result = CharsetCoderResult.OVERFLOW
            }
        }

        while (source.hasRemaining()) {
            if (target.remaining == 0) {
                result = CharsetCoderResult.OVERFLOW
                break
            }
            val c = source.get().code
            val ascii = directAscii(c, restricted)
            if (direct) {
                when {
                    c == shift -> {
                        target.putCharsetByte(shift.toByte())
                        if (target.remaining > 0) {
                            target.putCharsetByte(MINUS.toByte())
                            offsets?.put(index)
                            offsets?.put(index++)
                        } else {
                            offsets?.put(index++)
                            errorBuffer[0] = MINUS.toByte()
                            errorBufferLength = 1
                            result = CharsetCoderResult.OVERFLOW
                            break
                        }
                    }
                    ascii -> {
                        target.putCharsetByte(c.toByte())
                        offsets?.put(index++)
                    }
                    else -> {
                        source.position--
                        target.putCharsetByte(shift.toByte())
                        offsets?.put(index)
                        direct = false
                        counter = 0
                    }
                }
            } else if (ascii) {
                direct = true
                source.position--
                if (counter != 0) emit(symbol(bits), index - 1)
                if (imap || digit(c, false) != -1) emit(MINUS.toByte(), index - 1)
            } else {
                // Three UTF-16 code units produce eight sextets, in groups of 2, 3 and 3.
                val start = target.position
                val count = if (counter == 0) 2 else 3
                val lowBits = when (counter) { 0 -> 4; 1 -> 2; else -> 0 }
                val topShift = lowBits + (count - 1) * 6
                val out = minOf(count, target.remaining)
                fun sextet(i: Int): Byte {
                    val value = (c ushr (topShift - 6 * i)) and 63
                    return symbol(if (i == 0 && counter != 0) bits or value else value)
                }
                for (i in 0 until out) target.putCharsetByte(sextet(i))
                if (offsets != null) {
                    repeat(target.position - start) { offsets.put(index) }
                    index++
                }
                if (out < count) {
                    for (i in out until count) errorBuffer[i - out] = sextet(i)
                    errorBufferLength = count - out
                    result = CharsetCoderResult.OVERFLOW
                }
                bits = (c and ((1 shl lowBits) - 1)) shl (6 - lowBits)
                counter = if (counter == 2) 0 else counter + 1
            }
        }
        if (flush && !source.hasRemaining()) {
            if (!direct) {
                if (counter != 0) emit(symbol(bits), index - 1)
                emit(MINUS.toByte(), index - 1)
            }
            fromUnicodeStatus = version or DIRECT
        } else {
            fromUnicodeStatus = version or (if (direct) DIRECT else 0) or ((counter and 255) shl 16) or bits
        }
        return result
    }
}
