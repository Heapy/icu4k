// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2008-2011, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.util.BinaryBuffer

private const val ASCII_PREV = 0x40
private const val MIDDLE = 0x90
private const val RADIX = 243
private const val SQUARE = RADIX * RADIX
private const val TWO = 64 + 43 * RADIX
private const val THREE = TWO + 3 * SQUARE
private const val POS_2 = MIDDLE + 64
private const val POS_3 = POS_2 + 43
private const val NEG_2 = MIDDLE - 64
private const val NEG_3 = NEG_2 - 43

private fun pivot(c: Int): Int = when (c) {
    in 0x3040..0x309f -> 0x3070
    in 0x4e00..0x9fa5 -> 0x4e00 + TWO
    in 0xac00..0xd7a3 -> (0xac00 + 0xd7a3) / 2
    else -> (c and 0x7f.inv()) + ASCII_PREV
}

// Twenty controls can serve as trailing bytes. Whitespace and the other controls are reserved.
private fun trailByte(index: Int): Int = when {
    index < 6 -> index + 1
    index < 16 -> index + 10
    index < 20 -> index + 12
    else -> index + 13
}

private fun trailIndex(b: Int): Int = when (b) {
    in 1..6 -> b - 1
    in 16..25 -> b - 10
    in 28..31 -> b - 12
    in 33..255 -> b - 13
    else -> -1
}

internal class CharsetBocu1Encoder : CharsetEncoderRuntime(4, byteArrayOf(0x1a)) {
    private val packed = ByteArray(4)

    private fun pack(delta: Int): Int {
        val length: Int
        val start: Int
        var n: Int
        when {
            delta in -TWO until TWO -> {
                length = 2
                start = if (delta > 0) POS_2 else NEG_2
                n = delta - if (delta > 0) 64 else -64
            }
            delta in -THREE until THREE -> {
                length = 3
                start = if (delta > 0) POS_3 else NEG_3
                n = delta - if (delta > 0) TWO else -TWO
            }
            else -> {
                length = 4
                start = if (delta > 0) 0xfe else 0x22
                n = delta - if (delta > 0) THREE else -THREE
            }
        }
        for (i in length - 1 downTo 1) {
            packed[i] = trailByte(n.mod(RADIX)).toByte()
            n = n.floorDiv(RADIX)
        }
        packed[0] = (start + n).toByte()
        return length
    }

    override fun encodeLoop(
        source: CharsetCharBuffer, target: BinaryBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
    ): CharsetCoderResult {
        var prev = fromUnicodeStatus.takeUnless { it == 0 } ?: ASCII_PREV
        val base = source.position
        var pending = fromUChar32 != 0 && target.remaining > 0
        var c = fromUChar32
        var result = CharsetCoderResult.UNDERFLOW
        while (pending || source.hasRemaining()) {
            if (target.remaining == 0) {
                result = CharsetCoderResult.OVERFLOW
                break
            }
            val index = if (pending) -1 else source.position - base
            if (!pending) c = source.get().code
            if (c <= 0x20) {
                if (c != 0x20) prev = ASCII_PREV
                target.putCharsetByte(c.toByte())
                offsets?.put(index)
                continue
            }
            if (c in 0xd800..0xdbff) {
                if (source.hasRemaining()) {
                    val trail = source.get(source.position).code
                    if (trail in 0xdc00..0xdfff) {
                        source.position++
                        c = ((c - 0xd800) shl 10) + trail - 0xdc00 + 0x10000
                    }
                } else {
                    // A final lead is held for the next chunk. ICU's re-entry path negates it again.
                    c = -c
                    if (!pending) break
                }
            }
            pending = false
            val delta = c - prev
            prev = pivot(c)
            if (delta in -64..63) {
                target.putCharsetByte((MIDDLE + delta).toByte())
                offsets?.put(index)
                continue
            }
            val size = pack(delta)
            val written = minOf(size, target.remaining)
            if (written < size) {
                packed.copyInto(errorBuffer, 0, written, size)
                errorBufferLength = size - written
                result = CharsetCoderResult.OVERFLOW
            }
            repeat(written) {
                target.putCharsetByte(packed[it])
                offsets?.put(index)
            }
            if (written < size) break
        }
        fromUChar32 = if (c < 0) -c else 0
        fromUnicodeStatus = prev
        return result
    }
}

internal class CharsetBocu1Decoder : CharsetDecoderRuntime(4) {
    override fun decodeLoop(
        source: BinaryBuffer, target: CharsetCharBuffer, offsets: CharsetIntBuffer?, flush: Boolean,
    ): CharsetCoderResult {
        var prev = toUnicodeStatus.takeUnless { it == 0 } ?: ASCII_PREV
        var delta = mode shr 2
        var count = mode and 3
        var pending = toULength
        val base = source.position
        var index = if (pending == 0) 0 else -1
        var readTrail = count > 0 && pending > 0 && target.hasRemaining()
        var fast = !readTrail
        var result = CharsetCoderResult.UNDERFLOW

        decode@ while (true) {
            if (fast) {
                // ICU also saves the two fast-loop counters in mode on suspension.
                delta = source.remaining
                count = minOf(delta, target.remaining)
                while (count > 0) {
                    val b = source.getByte(source.position).toInt() and 255
                    val c: Int
                    if (b in NEG_2 until POS_2) {
                        c = prev + b - MIDDLE
                        if (c >= 0x3000) break
                        prev = pivot(c)
                    } else if (b <= 0x20) {
                        c = b
                        if (b != 0x20) prev = ASCII_PREV
                    } else break
                    target.put(c.toChar())
                    offsets?.put(source.position - base)
                    source.position++
                    count--
                }
                index = source.position - base
                fast = false
            }

            val c: Int
            if (readTrail) {
                while (count > 0) {
                    if (source.remaining == 0) break@decode
                    val b = source.readUnsignedByte()
                    toUBytesArray[pending++] = b.toByte()
                    val value = trailIndex(b)
                    if (value < 0) {
                        result = CharsetCoderResult.malformedForLength(1)
                        break@decode
                    }
                    delta += value * when (count) {
                        1 -> 1
                        2 -> RADIX
                        else -> SQUARE
                    }
                    count--
                }
                pending = 0
                c = prev + delta
                if (c > 0x10ffff) {
                    result = CharsetCoderResult.malformedForLength(1)
                    break
                }
                readTrail = false
            } else {
                if (source.remaining == 0) break
                if (!target.hasRemaining()) {
                    result = CharsetCoderResult.OVERFLOW
                    break
                }
                val lead = source.readUnsignedByte()
                when {
                    lead in NEG_2 until POS_2 -> {
                        c = prev + lead - MIDDLE
                        fast = c < 0x3000
                    }
                    lead <= 0x20 -> {
                        if (lead != 0x20) prev = ASCII_PREV
                        target.put(lead.toChar())
                        offsets?.put(index)
                        index = source.position - base
                        continue
                    }
                    lead in NEG_3 until POS_3 && source.remaining > 0 -> {
                        delta = if (lead >= POS_2) (lead - POS_2) * RADIX + 64 else (lead - NEG_2) * RADIX - 64
                        val trail = source.readUnsignedByte()
                        val value = trailIndex(trail)
                        c = prev + delta + value
                        if (value < 0 || c !in 0..0x10ffff) {
                            toUBytesArray[0] = lead.toByte()
                            toUBytesArray[1] = trail.toByte()
                            pending = 2
                            result = CharsetCoderResult.malformedForLength(2)
                            break
                        }
                    }
                    lead == 0xff -> {
                        prev = ASCII_PREV
                        index = source.position - base
                        continue
                    }
                    else -> {
                        toUBytesArray[0] = lead.toByte()
                        pending = 1
                        when {
                            lead == 0xfe -> {
                                delta = THREE
                                count = 3
                            }
                            lead >= POS_3 -> {
                                delta = (lead - POS_3) * SQUARE + TWO
                                count = 2
                            }
                            lead >= POS_2 -> {
                                delta = (lead - POS_2) * RADIX + 64
                                count = 1
                            }
                            lead >= NEG_3 -> {
                                delta = (lead - NEG_2) * RADIX - 64
                                count = 1
                            }
                            lead > 0x21 -> {
                                delta = (lead - NEG_3) * SQUARE - TWO
                                count = 2
                            }
                            else -> {
                                delta = -RADIX * SQUARE - THREE
                                count = 3
                            }
                        }
                        readTrail = true
                        continue
                    }
                }
            }

            prev = pivot(c)
            if (c <= 0xffff) {
                target.put(c.toChar())
                offsets?.put(index)
            } else {
                target.put(((c ushr 10) + 0xd7c0).toChar())
                val trail = ((c and 1023) + 0xdc00).toChar()
                if (target.hasRemaining()) {
                    target.put(trail)
                    offsets?.put(index)
                    offsets?.put(index)
                } else {
                    offsets?.put(index)
                    charErrorBufferArray[0] = trail
                    charErrorBufferLength = 1
                    result = CharsetCoderResult.OVERFLOW
                    break
                }
            }
            index = source.position - base
        }
        toUnicodeStatus = if (result.isMalformed()) ASCII_PREV else prev
        mode = if (result.isMalformed()) 0 else (delta shl 2) or count
        toULength = pending
        return result
    }
}
