// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2005-2012, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.charset.CharsetCharBuffer
import io.github.heapy.icu4k.charset.CharsetCodingErrorAction
import io.github.heapy.icu4k.charset.CharsetCodingException
import io.github.heapy.icu4k.charset.CharsetICU
import io.github.heapy.icu4k.util.BinaryBuffer
import io.github.heapy.icu4k.util.ICUUncheckedIOException

/** Incrementally decode a matched byte stream. Closing the reader closes its source. */
class CharsetReader internal constructor(private val input: CharsetInput, charset: CharsetICU) : AutoCloseable {
    private val decoder = charset.newDecoder()
        .onMalformedInput(CharsetCodingErrorAction.REPLACE)
        .onUnmappableCharacter(CharsetCodingErrorAction.REPLACE)
    private val bytes = BinaryBuffer(ByteArray(4096)).apply { limit = 0 }
    private var eof = false
    private var finished = false
    private var closed = false
    private var pendingOutput = false
    private val one = CharArray(1)

    fun read(): Int = if (read(one) == -1) -1 else one[0].code

    /** Return the number of UTF-16 units read, zero for an empty request, or -1 at the end. */
    fun read(destination: CharArray, offset: Int = 0, length: Int = destination.size - offset): Int {
        if (closed) throw ICUUncheckedIOException("Reader is closed")
        if (offset < 0 || length < 0 || offset > destination.size - length) throw IndexOutOfBoundsException()
        if (length == 0) return 0
        val out = CharsetCharBuffer(destination, offset, length)
        while (!finished) {
            if (bytes.remaining == 0 && !pendingOutput && !eof) {
                val count = input.read(bytes.bytes, 0, bytes.capacity)
                if (count == 0 || count !in -1..bytes.capacity) throw ICUUncheckedIOException("Invalid byte count: $count")
                eof = count < 0
                bytes.position = 0
                bytes.limit = maxOf(0, count)
            }
            val result = decoder.decode(bytes, out, flush = eof)
            if (result.isError()) throw CharsetCodingException(result)
            pendingOutput = result.isOverflow()
            finished = eof && !pendingOutput
            if (out.position > 0) return out.position
            if (pendingOutput) throw ICUUncheckedIOException("Decoder made no progress")
        }
        return -1
    }

    /** Read at most [maxLength] UTF-16 units. Nonpositive limits mean unlimited input. */
    fun readText(maxLength: Int = -1): String {
        var remaining = if (maxLength > 0) maxLength else Int.MAX_VALUE
        val chars = CharArray(minOf(1024, remaining))
        return buildString {
            while (remaining > 0) {
                val count = this@CharsetReader.read(chars, 0, minOf(remaining, chars.size))
                if (count < 0) break
                appendRange(chars, 0, count)
                remaining -= count
            }
        }
    }

    override fun close() {
        if (!closed) {
            closed = true
            input.close()
        }
    }
}
