// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

/** SCSU text compressor with ICU's two-character lookahead and window replacement policy. */
class UnicodeCompressor {
    private val offsets = SCSU.INITIAL.copyOf()
    private val counts = IntArray(256)
    private val timestamps = IntArray(8)
    private var time = 0
    private var window = 0
    private var unicode = false

    fun reset() {
        SCSU.INITIAL.copyInto(offsets)
        counts.fill(0)
        timestamps.fill(0)
        time = 0
        window = 0
        unicode = false
    }

    private fun select(index: Int) {
        window = index
        timestamps[index] = ++time
        unicode = false
    }

    private fun dynamic(c: Int): Int {
        for (i in 7 downTo 0) {
            if (c - offsets[i] in 0..127) {
                timestamps[i]++
                return i
            }
        }
        return -1
    }

    private fun oldest(): Int {
        var index = 7
        for (i in 6 downTo 0) if (timestamps[i] < timestamps[index]) index = i
        return index
    }

    /** Return the number of bytes written. Resume at the input offset advanced by [charsRead]. */
    fun compress(
        charBuffer: CharArray, charBufferStart: Int, charBufferLimit: Int, charsRead: IntArray?,
        byteBuffer: ByteArray, byteBufferStart: Int, byteBufferLimit: Int,
    ): Int {
        require(byteBuffer.size >= 4 && byteBufferLimit - byteBufferStart >= 4) { "byteBuffer.length < 4" }
        var src = charBufferStart
        var dst = byteBufferStart
        fun emit(b: Int) {
            if (dst !in byteBuffer.indices) throw IndexOutOfBoundsException()
            byteBuffer[dst++] = b.toByte()
        }
        fun unit(c: Int) {
            val high = c ushr 8
            if (high in 0xe0..0xf2) emit(0xf0)
            emit(high)
            emit(c)
        }
        fun startUnicode(c: Int) {
            emit(0x0f)
            unit(c)
            unicode = true
        }
        fun peek(position: Int): Int {
            if (position >= charBufferLimit) return -1
            if (position !in charBuffer.indices) throw IndexOutOfBoundsException()
            return charBuffer[position].code
        }

        while (src < charBufferLimit && dst < byteBufferLimit) {
            val c = peek(src)
            val next = peek(src + 1)
            val room = byteBufferLimit - dst
            if (!unicode && c < 128) {
                if (!SCSU.direct(c)) {
                    if (room < 2) break
                    emit(1)
                }
                emit(c)
            } else if (!unicode && c - offsets[window] in 0..127) {
                emit(c - offsets[window] + 128)
            } else if (!unicode && !compressible(c)) {
                if (next != -1 && compressible(next)) {
                    if (room < 3) break
                    emit(0x0e)
                    emit(c ushr 8)
                    emit(c)
                } else {
                    if (room < 4) break
                    startUnicode(c)
                }
            } else if (unicode && (!compressible(c) || !compressible(next))) {
                if (room < 3) break
                unit(c)
            } else if (unicode && c < 128) {
                if (room < 2) break
                if (next in 0..127 && SCSU.direct(c)) {
                    emit(0xe0 + window)
                    select(window)
                } else emit(0)
                emit(c)
            } else {
                val dynamic = dynamic(c)
                val fixed = if (dynamic < 0 && !unicode) staticWindow(c) else -1
                if (dynamic >= 0) {
                    val base = offsets[dynamic]
                    val change = next - base in 0..127 && (unicode || peek(src + 2) - base in 0..127)
                    if (change) {
                        if (room < 2) break
                        emit((if (unicode) 0xe0 else 0x10) + dynamic)
                        emit(c - base + 128)
                        select(dynamic)
                    } else if (unicode) {
                        if (room < 3) break
                        unit(c)
                    } else {
                        if (room < 2) break
                        emit(1 + dynamic)
                        emit(c - base + 128)
                    }
                } else if (fixed >= 0 && next - SCSU.STATIC[fixed] !in 0..127) {
                    if (room < 2) break
                    emit(1 + fixed)
                    emit(c - SCSU.STATIC[fixed])
                } else {
                    val index = indexFor(c)
                    // ICU counts the candidate even when the caller must retry it with a fresh buffer.
                    val define = ++counts[index] > 1 || index == indexFor(next) && index == indexFor(peek(src + 2))
                    if (define) {
                        if (room < 3) break
                        val chosen = oldest()
                        emit((if (unicode) 0xe8 else 0x18) + chosen)
                        emit(index)
                        offsets[chosen] = SCSU.offset(index)
                        emit(c - offsets[chosen] + 128)
                        select(chosen)
                    } else if (unicode) {
                        if (room < 3) break
                        unit(c)
                    } else {
                        if (room < 4) break
                        startUnicode(c)
                    }
                }
            }
            src++
        }
        if (charsRead != null) {
            if (charsRead.isEmpty()) throw IndexOutOfBoundsException()
            charsRead[0] = src - charBufferStart
        }
        return dst - byteBufferStart
    }

    companion object {
        fun compress(buffer: String): ByteArray = compress(buffer.toCharArray(), 0, buffer.length)

        fun compress(buffer: CharArray, start: Int, limit: Int): ByteArray {
            val result = ByteArray(maxOf(4, 3 * (limit - start) + 1))
            val count = UnicodeCompressor().compress(buffer, start, limit, null, result, 0, result.size)
            return result.copyOf(count)
        }

        private fun compressible(c: Int): Boolean = c < 0x3400 || c >= 0xe000

        private fun staticWindow(c: Int): Int {
            for (i in 7 downTo 0) if (c - SCSU.STATIC[i] in 0..127) return i
            return -1
        }

        private fun indexFor(c: Int): Int = when (c) {
            in 0xc0..0x13f -> 0xf9
            in 0x250..0x2cf -> 0xfa
            in 0x370..0x3ef -> 0xfb
            in 0x530..0x58f -> 0xfc
            in 0x3040..0x309f -> 0xfd
            in 0x30a0..0x311f -> 0xfe
            in 0xff60..0xff9e -> 0xff
            in 0x80..0x33ff -> c ushr 7
            in 0xe000..0xffff -> (c - SCSU.GAP) ushr 7
            else -> 0
        }
    }
}
