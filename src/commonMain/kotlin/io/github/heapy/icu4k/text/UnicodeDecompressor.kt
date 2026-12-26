// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

/** Incremental SCSU decompression using the original ICU text API's three-byte carry buffer. */
class UnicodeDecompressor {
    private val offsets = SCSU.INITIAL.copyOf()
    private var window = 0
    private var unicode = false
    private val pending = ByteArray(3)
    private var buffered = 0

    fun reset() {
        SCSU.INITIAL.copyInto(offsets)
        window = 0
        unicode = false
        buffered = 0
    }

    /** Return the number of UTF-16 units produced. [bytesRead] also counts any buffered suffix. */
    fun decompress(
        byteBuffer: ByteArray, byteBufferStart: Int, byteBufferLimit: Int, bytesRead: IntArray?,
        charBuffer: CharArray, charBufferStart: Int, charBufferLimit: Int,
    ): Int {
        require(charBuffer.size >= 2 && charBufferLimit - charBufferStart >= 2) { "charBuffer.length < 2" }
        var src = byteBufferStart
        var dst = charBufferStart
        if (buffered > 0) {
            val count = minOf(pending.size - buffered, byteBufferLimit - src)
            byteBuffer.copyInto(pending, buffered, src, src + count)
            buffered = 0
            // The text API processes the entire carry buffer, including retained bytes after a short refill.
            dst += decompress(pending, 0, pending.size, null, charBuffer, dst, charBufferLimit)
            src += count
        }

        fun next(): Int {
            if (src !in byteBuffer.indices) throw IndexOutOfBoundsException()
            return byteBuffer[src++].toInt() and 255
        }
        fun put(unit: Int) {
            if (dst !in charBuffer.indices) throw IndexOutOfBoundsException()
            charBuffer[dst++] = unit.toChar()
        }

        while (src < byteBufferLimit && dst < charBufferLimit) {
            val command = next()
            val need = if (unicode) when (command) {
                in 0xe0..0xe7 -> 0
                0xf0, 0xf1 -> 2
                else -> 1
            } else when (command) {
                in 1..8, in 0x18..0x1f -> 1
                0x0b, 0x0e -> 2
                else -> 0
            }
            val needsPair = !unicode && command >= 0x80 && offsets[window] > 0xffff
            if (byteBufferLimit - src < need || needsPair && dst + 1 >= charBufferLimit) {
                val count = byteBufferLimit - (src - 1)
                if (count > pending.size) throw IndexOutOfBoundsException()
                byteBuffer.copyInto(pending, 0, src - 1, byteBufferLimit)
                buffered = count
                src = byteBufferLimit
                break
            }
            when {
                command == (if (unicode) 0xf1 else 0x0b) -> {
                    val high = next()
                    window = high ushr 5
                    offsets[window] = 0x10000 + ((((high and 31) shl 8) or next()) shl 7)
                    unicode = false
                }
                command == (if (unicode) 0xf0 else 0x0e) -> put((next() shl 8) or next())
                unicode && command in 0xe8..0xef || !unicode && command in 0x18..0x1f -> {
                    window = command and 7
                    offsets[window] = SCSU.offset(next())
                    unicode = false
                }
                unicode && command in 0xe0..0xe7 || !unicode && command in 0x10..0x17 -> {
                    window = command and 7
                    unicode = false
                }
                unicode -> put((command shl 8) or next())
                command == 0x0f -> unicode = true
                command == 0x0c -> continue
                command in 1..8 -> {
                    val b = next()
                    put(if (b < 128) SCSU.STATIC[command - 1] + b else offsets[command - 1] + b - 128)
                }
                command < 128 -> put(command)
                needsPair -> {
                    val cp = offsets[window] + command - 128
                    put(0xd7c0 + (cp ushr 10))
                    put(0xdc00 + (cp and 1023))
                }
                else -> put(offsets[window] + command - 128)
            }
        }
        if (bytesRead != null) {
            if (bytesRead.isEmpty()) throw IndexOutOfBoundsException()
            bytesRead[0] = src - byteBufferStart
        }
        return dst - charBufferStart
    }

    companion object {
        fun decompress(buffer: ByteArray): String = decompress(buffer, 0, buffer.size).concatToString()

        fun decompress(buffer: ByteArray, start: Int, limit: Int): CharArray {
            val result = CharArray(maxOf(2, 2 * (limit - start)))
            val count = UnicodeDecompressor().decompress(buffer, start, limit, null, result, 0, result.size)
            return result.copyOf(count)
        }
    }
}
