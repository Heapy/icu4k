// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.Utility

/** Legacy BMP map with optional suffix/prefix overlap between compacted 32-entry blocks. */
@Deprecated("Use a code point trie for new data")
class CompactCharArray private constructor(
    private val indices: CharArray, private var values: CharArray, private var hashes: IntArray?,
    private val defaultValue: Char,
) {
    companion object {
        const val UNICODECOUNT = 65536
        const val BLOCKSHIFT = 5
        private const val BLOCK = 1 shl BLOCKSHIFT
        private const val COUNT = UNICODECOUNT / BLOCK
    }

    constructor(defaultValue: Char = '\u0000') : this(
        CharArray(COUNT) { (it shl BLOCKSHIFT).toChar() }, CharArray(UNICODECOUNT) { defaultValue },
        IntArray(COUNT), defaultValue,
    )

    constructor(indexArray: CharArray, newValues: CharArray) : this(indexArray, newValues, null, '\u0000') {
        require(indices.size == COUNT && indices.all { it.code < values.size + BLOCK }) { "Index out of bounds." }
    }

    constructor(indexArray: String, valueArray: String) :
        this(Utility.RLEStringToCharArray(indexArray), Utility.RLEStringToCharArray(valueArray))

    fun elementAt(index: Char): Char {
        val offset = indices[index.code ushr BLOCKSHIFT].code + (index.code and (BLOCK - 1))
        return values.getOrNull(offset) ?: defaultValue
    }

    fun setElementAt(index: Char, value: Char) = setElementAt(index, index, value)

    fun setElementAt(start: Char, end: Char, value: Char) {
        val blocks = hashes ?: expand()
        for (i in start.code..end.code) {
            values[i] = value
            val block = i ushr BLOCKSHIFT
            blocks[block] = (blocks[block] + (value.code shl 1)) or 1
        }
    }

    private fun expand(): IntArray {
        values = CharArray(UNICODECOUNT) { elementAt(it.toChar()) }
        for (i in indices.indices) indices[i] = (i shl BLOCKSHIFT).toChar()
        // The character implementation starts a fresh change history on expansion.
        return IntArray(COUNT).also { hashes = it }
    }

    fun compact() = compact(true)

    fun compact(exhaustive: Boolean) {
        val blocks = hashes ?: return
        val target = if (exhaustive) CharArray(UNICODECOUNT) else values
        var used = 0
        var untouched = -1
        for (i in indices.indices) {
            val hash = blocks[i]
            if (hash == 0 && untouched >= 0) {
                indices[i] = untouched.toChar()
                continue
            }
            val start = i shl BLOCKSHIFT
            var dest = -1
            for (j in i - 1 downTo 0) {
                if (blocks[j] == hash && Utility.arrayRegionMatches(values, start, values, j shl BLOCKSHIFT, BLOCK)) {
                    dest = indices[j].code
                    break
                }
            }
            if (dest < 0) {
                dest = if (exhaustive) overlap(start, target, used) else used
                val end = dest + BLOCK
                if (end > used) {
                    values.copyInto(target, used, start + used - dest, start + BLOCK)
                    used = end
                }
                // ICU records the original block start for all subsequent untouched blocks.
                if (hash == 0) untouched = start
            }
            indices[i] = dest.toChar()
        }
        values = target.copyOf(used)
        hashes = null
    }

    private fun overlap(start: Int, target: CharArray, used: Int): Int {
        for (i in 0 until used) {
            if (values[start] == target[i] &&
                Utility.arrayRegionMatches(values, start, target, i, minOf(BLOCK, used - i))) return i
        }
        return used
    }

    fun getIndexArray(): CharArray = indices
    fun getValueArray(): CharArray = values

    fun clone(): CompactCharArray = CompactCharArray(indices.copyOf(), values.copyOf(), hashes?.copyOf(), defaultValue)

    override fun equals(other: Any?): Boolean {
        if (other === this) return true
        if (other !is CompactCharArray) return false
        for (i in 0 until UNICODECOUNT) if (elementAt(i.toChar()) != other.elementAt(i.toChar())) return false
        return true
    }

    override fun hashCode(): Int {
        var hash = 0
        for (i in values.indices step (values.size / 16).coerceIn(1, 3)) hash = hash * 37 + values[i].code
        return hash
    }
}
