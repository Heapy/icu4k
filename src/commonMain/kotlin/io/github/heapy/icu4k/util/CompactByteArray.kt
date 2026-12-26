// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.Utility

/** Legacy BMP byte map. Compaction shares complete 128-entry blocks. */
@Deprecated("Use a code point trie for new data")
class CompactByteArray private constructor(
    private val indices: CharArray, private var values: ByteArray, private var hashes: IntArray?,
) {
    companion object {
        const val UNICODECOUNT = 65536
        private const val SHIFT = 7
        private const val BLOCK = 1 shl SHIFT
        private const val COUNT = UNICODECOUNT / BLOCK
    }

    constructor(defaultValue: Byte = 0) : this(
        CharArray(COUNT) { (it shl SHIFT).toChar() }, ByteArray(UNICODECOUNT) { defaultValue }, IntArray(COUNT),
    )

    constructor(indexArray: CharArray, newValues: ByteArray) : this(indexArray, newValues, null) {
        require(indices.size == COUNT && indices.all { it.code < values.size + BLOCK }) { "Index out of bounds." }
    }

    constructor(indexArray: String, valueArray: String) :
        this(Utility.RLEStringToCharArray(indexArray), Utility.RLEStringToByteArray(valueArray))

    fun elementAt(index: Char): Byte {
        val offset = indices[index.code ushr SHIFT].code + (index.code and (BLOCK - 1))
        if (offset >= values.size) throw IndexOutOfBoundsException()
        return values[offset]
    }

    fun setElementAt(index: Char, value: Byte) = setElementAt(index, index, value)

    fun setElementAt(start: Char, end: Char, value: Byte) {
        val blocks = hashes ?: expand()
        for (i in start.code..end.code) {
            values[i] = value
            val block = i ushr SHIFT
            blocks[block] = (blocks[block] + (value.toInt() shl 1)) or 1
        }
    }

    private fun expand(): IntArray {
        val blocks = IntArray(COUNT)
        values = ByteArray(UNICODECOUNT) { i ->
            val value = elementAt(i.toChar())
            val block = i ushr SHIFT
            blocks[block] = (blocks[block] + (value.toInt() shl 1)) or 1
            value
        }
        for (i in indices.indices) indices[i] = (i shl SHIFT).toChar()
        hashes = blocks
        return blocks
    }

    fun compact() = compact(false)

    /** Both ICU byte-array compaction modes share whole blocks. */
    @Suppress("UNUSED_PARAMETER")
    fun compact(exhaustive: Boolean) {
        val blocks = hashes ?: return
        var count = 0
        var untouched = -1
        for (i in indices.indices) {
            val hash = blocks[i]
            if (hash == 0 && untouched >= 0) {
                indices[i] = untouched.toChar()
                continue
            }
            val start = i shl SHIFT
            var j = 0
            while (j < count && (blocks[j] != hash ||
                !Utility.arrayRegionMatches(values, start, values, j shl SHIFT, BLOCK))) j++
            val dest = j shl SHIFT
            if (j == count) {
                values.copyInto(values, dest, start, start + BLOCK)
                blocks[j] = hash
                count++
                if (hash == 0) untouched = dest
            }
            indices[i] = dest.toChar()
        }
        values = values.copyOf(count * BLOCK)
        hashes = null
    }

    fun getIndexArray(): CharArray = indices
    fun getValueArray(): ByteArray = values

    fun clone(): CompactByteArray = CompactByteArray(indices.copyOf(), values.copyOf(), hashes?.copyOf())

    override fun equals(other: Any?): Boolean {
        if (other === this) return true
        if (other !is CompactByteArray) return false
        for (i in 0 until UNICODECOUNT) if (elementAt(i.toChar()) != other.elementAt(i.toChar())) return false
        return true
    }

    override fun hashCode(): Int {
        var hash = 0
        for (i in values.indices step (values.size / 16).coerceIn(1, 3)) hash = hash * 37 + values[i]
        return hash
    }
}
