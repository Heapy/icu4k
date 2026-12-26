// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

/** The ICU table format packs bytes in pairs and prefixes every payload with a 32-bit element count. */
internal object ICUDataRLE {
    private const val ESCAPE = 0xa5a5
    private const val BYTE_ESCAPE = 0xa5

    fun encode(values: IntArray): String = encode(values.size, 32) { values[it] }
    fun encode(values: ShortArray): String = encode(values.size, 16) { values[it].toInt() and 0xffff }
    fun encode(values: CharArray): String = encode(values.size, 16) { values[it].code }
    fun encode(values: ByteArray): String = encode(values.size, 8) { values[it].toInt() and 255 }

    private inline fun encode(length: Int, bits: Int, at: (Int) -> Int): String {
        if (length == 0) throw IndexOutOfBoundsException()
        val writer = Writer(bits, length)
        val max = if (bits == 8) 255 else 65535
        var start = 0
        while (start < length) {
            val value = at(start)
            var end = start + 1
            while (end < length && end - start < max && at(end) == value) end++
            writer.run(value, end - start)
            start = end
        }
        return writer.finish()
    }

    private class Writer(val bits: Int, length: Int) {
        private val buffer = StringBuilder().append((length ushr 16).toChar()).append(length.toChar())
        private val escape = if (bits == 8) BYTE_ESCAPE else ESCAPE
        private var high = -1

        private fun write(value: Int) {
            if (bits == 8) {
                if (high == -1) high = value
                else {
                    buffer.append(((high shl 8) or value).toChar())
                    high = -1
                }
            } else {
                if (bits == 32) buffer.append((value ushr 16).toChar())
                buffer.append(value.toChar())
            }
        }

        private fun literal(value: Int) {
            if (value == escape) write(escape)
            write(value)
        }

        fun run(value: Int, size: Int) {
            if (size < 4) {
                repeat(size) { literal(value) }
            } else {
                // A count equal to the escape marker would decode as a literal marker.
                if (size == escape) literal(value)
                write(escape)
                write(if (size == escape) size - 1 else size)
                write(value)
            }
        }

        fun finish(): String {
            if (high != -1) write(0)
            return buffer.toString()
        }
    }

    private fun length(s: String): Int {
        if (s.length < 2) throw IndexOutOfBoundsException()
        return (s[0].code shl 16) or s[1].code
    }

    fun ints(s: String): IntArray = IntArray(length(s)).also { out ->
        decode(s, out.size, 32) { i, value -> out[i] = value }
    }

    fun shorts(s: String): ShortArray = ShortArray(length(s)).also { out ->
        decode(s, out.size, 16) { i, value -> out[i] = value.toShort() }
    }

    fun chars(s: String): CharArray = CharArray(length(s)).also { out ->
        decode(s, out.size, 16) { i, value -> out[i] = value.toChar() }
    }

    fun bytes(s: String): ByteArray = ByteArray(length(s)).also { out ->
        decode(s, out.size, 8) { i, value -> out[i] = value.toByte() }
    }

    private class Reader(val s: String, val bits: Int) {
        var index = 2
        var low = false

        fun next(): Int {
            if (bits == 8 && low) {
                low = false
                return s[index - 1].code and 255
            }
            if (index >= s.length) throw IndexOutOfBoundsException()
            val unit = s[index++].code
            return when (bits) {
                8 -> {
                    low = true
                    unit ushr 8
                }
                16 -> unit
                else -> {
                    if (index >= s.length) throw IndexOutOfBoundsException()
                    (unit shl 16) or s[index++].code
                }
            }
        }
    }

    private inline fun decode(s: String, size: Int, bits: Int, put: (Int, Int) -> Unit) {
        val escape = if (bits == 8) BYTE_ESCAPE else ESCAPE
        val input = Reader(s, bits)
        val limit = if (bits == 32) s.length and -2 else s.length
        var dst = 0
        while (when (bits) {
            8 -> dst < size
            16 -> input.index < limit
            else -> dst < size && input.index < limit
        }) {
            var value = input.next()
            var count = 1
            if (value == escape) {
                val n = input.next()
                if (n != escape) {
                    count = maxOf(0, n)
                    value = input.next()
                }
            }
            if (count > size - dst) throw IndexOutOfBoundsException()
            repeat(count) { put(dst++, value) }
        }
        if (bits == 8) check(input.index == limit) { "Excess data in RLE byte array string" }
        else check(dst == size && input.index == limit) {
            if (bits == 32) "Bad run-length encoded int array" else "Bad run-length encoded short array"
        }
    }
}
