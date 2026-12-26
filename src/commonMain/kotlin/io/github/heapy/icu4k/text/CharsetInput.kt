// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2005-2012, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.BinaryBuffer
import io.github.heapy.icu4k.util.ICUUncheckedIOException

/** A byte stream which can rewind the detector's sample. Report I/O failures via [ICUUncheckedIOException]. */
interface CharsetInput : AutoCloseable {
    fun mark(readLimit: Int)
    fun reset()

    /** Read up to [length] bytes. Return a positive count or -1 at the end for a nonempty request. */
    fun read(destination: ByteArray, offset: Int, length: Int): Int

    override fun close() {}

    companion object {
        /** Share the remaining bytes while keeping the caller's cursor independent. */
        fun from(buffer: BinaryBuffer): CharsetInput = object : CharsetInput {
            private val bytes = buffer.slice()
            private var mark = 0

            override fun mark(readLimit: Int) {
                mark = bytes.position
            }

            override fun reset() {
                bytes.position = mark
            }

            override fun read(destination: ByteArray, offset: Int, length: Int): Int {
                if (offset < 0 || length < 0 || offset > destination.size - length) throw IndexOutOfBoundsException()
                if (length == 0) return 0
                val count = minOf(length, bytes.remaining)
                if (count == 0) return -1
                if (bytes.hasArray) {
                    val start = bytes.arrayOffset + bytes.position
                    bytes.bytes.copyInto(destination, offset, start, start + count)
                    bytes.position += count
                } else {
                    repeat(count) { destination[offset + it] = bytes.readByte() }
                }
                return count
            }
        }
    }
}
