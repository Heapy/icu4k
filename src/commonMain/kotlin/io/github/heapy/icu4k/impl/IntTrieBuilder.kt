// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.text.UTF16
import io.github.heapy.icu4k.util.BinaryBuffer
import kotlin.math.abs

/** Builds and serializes an ICU Trie, retaining separate lead-unit and surrogate code point values. */
class IntTrieBuilder : TrieBuilder {
    private val data: IntArray
    private val initial: Int
    private val leadUnit: Int

    constructor(other: IntTrieBuilder) : super(other) {
        data = IntArray(dataCapacity)
        other.data.copyInto(data, endIndex = dataLength)
        initial = other.initial
        leadUnit = other.leadUnit
    }

    constructor(
        aliasData: IntArray?, maxDataLength: Int, initialValue: Int, leadUnitValue: Int, latin1Linear: Boolean,
    ) : super() {
        require(maxDataLength >= DATA_BLOCK_LENGTH && (!latin1Linear || maxDataLength >= 1024)) {
            "Argument maxdatalength is too small"
        }
        data = aliasData ?: IntArray(maxDataLength)
        dataLength = DATA_BLOCK_LENGTH
        if (latin1Linear) repeat(256 ushr SHIFT) {
            index[it] = dataLength
            dataLength += DATA_BLOCK_LENGTH
        }
        data.fill(initialValue, 0, dataLength)
        initial = initialValue
        leadUnit = leadUnitValue
        dataCapacity = maxDataLength
        this.latin1Linear = latin1Linear
    }

    fun getValue(ch: Int, inBlockZero: BooleanArray? = null): Int {
        if (compacted || ch !in 0..0x10ffff) {
            if (inBlockZero != null) inBlockZero[0] = true
            return 0
        }
        val block = index[ch ushr SHIFT]
        if (inBlockZero != null) inBlockZero[0] = block == 0
        return data[abs(block) + (ch and MASK)]
    }

    fun setValue(ch: Int, value: Int): Boolean {
        if (compacted || ch !in 0..0x10ffff) return false
        val block = writableBlock(ch)
        if (block < 0) return false
        data[block + (ch and MASK)] = value
        return true
    }

    /** Set the half-open range from [start] to [limit], sharing repeated blocks. */
    fun setRange(start: Int, limit: Int, value: Int, overwrite: Boolean): Boolean {
        if (compacted || start !in 0..0x10ffff || limit !in start..0x110000) return false
        if (start == limit) return true
        var c = start
        if (c and MASK != 0) {
            val block = writableBlock(c)
            if (block < 0) return false
            val next = (c + DATA_BLOCK_LENGTH) and MASK.inv()
            if (next > limit) {
                fillBlock(block, c and MASK, limit and MASK, value, overwrite)
                return true
            }
            fillBlock(block, c and MASK, DATA_BLOCK_LENGTH, value, overwrite)
            c = next
        }
        val alignedLimit = limit and MASK.inv()
        var shared = if (value == initial) 0 else -1
        while (c < alignedLimit) {
            val i = c ushr SHIFT
            val block = index[i]
            if (block > 0) {
                fillBlock(block, 0, DATA_BLOCK_LENGTH, value, overwrite)
            } else if (data[-block] != value && (block == 0 || overwrite)) {
                if (shared < 0) {
                    shared = writableBlock(c)
                    if (shared < 0) return false
                    fillBlock(shared, 0, DATA_BLOCK_LENGTH, value, true)
                }
                index[i] = -shared
            }
            c += DATA_BLOCK_LENGTH
        }
        if (limit > alignedLimit) {
            val block = writableBlock(c)
            if (block < 0) return false
            fillBlock(block, 0, limit and MASK, value, overwrite)
        }
        return true
    }

    private fun fillBlock(block: Int, start: Int, end: Int, value: Int, overwrite: Boolean) {
        if (overwrite) data.fill(value, block + start, block + end)
        else for (i in block + start until block + end) if (data[i] == initial) data[i] = value
    }

    private fun allocate(): Int {
        if (dataLength + DATA_BLOCK_LENGTH > dataCapacity) return -1
        val block = dataLength
        dataLength += DATA_BLOCK_LENGTH
        return block
    }

    private fun writableBlock(ch: Int): Int {
        val i = ch ushr SHIFT
        if (index[i] > 0) return index[i]
        val src = abs(index[i])
        val dst = allocate()
        if (dst < 0) return -1
        index[i] = dst
        // The Java copy length is four blocks, including the bounds failure near capacity.
        val length = DATA_BLOCK_LENGTH shl 2
        if (dst + length > data.size || src + length > data.size) throw IndexOutOfBoundsException()
        data.copyInto(data, dst, src, src + length)
        return dst
    }

    private fun compact(overlap: Boolean) {
        findUnusedBlocks()
        val overlapStart = DATA_BLOCK_LENGTH + if (latin1Linear) 256 else 0
        val step = if (overlap) GRANULARITY else DATA_BLOCK_LENGTH
        var end = DATA_BLOCK_LENGTH
        for (start in DATA_BLOCK_LENGTH until dataLength step DATA_BLOCK_LENGTH) {
            val block = start ushr SHIFT
            if (blockMap[block] < 0) continue
            if (start >= overlapStart) {
                var same = 0
                while (same <= end - DATA_BLOCK_LENGTH && !equal(data, same, start, DATA_BLOCK_LENGTH)) same += step
                if (same <= end - DATA_BLOCK_LENGTH) {
                    blockMap[block] = same
                    continue
                }
            }
            var shared = 0
            if (overlap && start >= overlapStart) {
                shared = DATA_BLOCK_LENGTH - GRANULARITY
                while (shared > 0 && !equal(data, end - shared, start, shared)) shared -= GRANULARITY
            }
            blockMap[block] = end - shared
            if (end < start + shared) data.copyInto(data, end, start + shared, start + DATA_BLOCK_LENGTH)
            end += DATA_BLOCK_LENGTH - shared
        }
        repeat(indexLength) { index[it] = blockMap[abs(index[it]) ushr SHIFT] }
        dataLength = end
    }

    private fun fold(manipulate: DataManipulate) {
        val leadStart = 0xd800 ushr SHIFT
        val leads = index.copyOfRange(leadStart, leadStart + SURROGATE_BLOCKS)
        var leadBlock = 0
        if (leadUnit != initial) {
            leadBlock = allocate()
            check(leadBlock >= 0) { "Internal error: Out of memory space" }
            fillBlock(leadBlock, 0, DATA_BLOCK_LENGTH, leadUnit, true)
        }
        index.fill(-leadBlock, leadStart, leadStart + SURROGATE_BLOCKS)
        var end = BMP_INDEX_LENGTH
        var cp = 0x10000
        while (cp < 0x110000) {
            if (index[cp ushr SHIFT] == 0) {
                cp += DATA_BLOCK_LENGTH
                continue
            }
            cp = cp and 0x3ff.inv()
            val block = sameIndexBlock(end, cp ushr SHIFT)
            val value = manipulate.getFoldedValue(cp, block + SURROGATE_BLOCKS)
            val lead = UTF16.getLeadSurrogate(cp).code
            if (value != getValue(lead)) {
                if (!setValue(lead, value)) throw IndexOutOfBoundsException("Data table overflow")
                if (block == end) {
                    val src = cp ushr SHIFT
                    index.copyInto(index, end, src, src + SURROGATE_BLOCKS)
                    end += SURROGATE_BLOCKS
                }
            }
            cp += 0x400
        }
        if (end >= MAX_INDEX_LENGTH) throw IndexOutOfBoundsException("Index table overflow")
        index.copyInto(index, BMP_INDEX_LENGTH + SURROGATE_BLOCKS, BMP_INDEX_LENGTH, end)
        leads.copyInto(index, BMP_INDEX_LENGTH)
        indexLength = end + SURROGATE_BLOCKS
    }

    private fun finish(manipulate: DataManipulate?, reduce: Boolean): Int {
        requireNotNull(manipulate) { "Parameters can not be null" }
        if (!compacted) {
            compact(false)
            fold(manipulate)
            compact(true)
            compacted = true
        }
        if (dataLength + (if (reduce) indexLength else 0) >= MAX_DATA_LENGTH) {
            throw IndexOutOfBoundsException("Data length too small")
        }
        return SHIFT or (INDEX_SHIFT shl 4) or (if (reduce) 0 else 0x100) or (if (latin1Linear) 0x200 else 0)
    }

    fun serialize(manipulate: DataManipulate?, reader: Trie.DataManipulate?): IntTrie {
        val options = finish(manipulate, false)
        val offsets = CharArray(indexLength) { (index[it] ushr INDEX_SHIFT).toChar() }
        return IntTrie(offsets, data.copyOf(dataLength), initial, options, reader)
    }

    /** Return the big-endian ICU binary length. A null destination only measures the result. */
    fun serialize(destination: BinaryBuffer?, reduceTo16Bits: Boolean, manipulate: DataManipulate?): Int {
        val options = finish(manipulate, reduceTo16Bits)
        val length = 16 + 2 * indexLength + dataLength * if (reduceTo16Bits) 2 else 4
        if (destination == null) return length
        destination.requireRemaining(length)
        val out = destination.slice()
        out.order = BinaryBuffer.ByteOrder.BIG_ENDIAN
        out.writeInt(0x54726965)
        out.writeInt(options)
        out.writeInt(indexLength)
        out.writeInt(dataLength)
        val base = if (reduceTo16Bits) indexLength else 0
        repeat(indexLength) { out.writeShort((index[it] + base) ushr INDEX_SHIFT) }
        if (reduceTo16Bits) repeat(dataLength) { out.writeShort(data[it] and 0xffff) }
        else repeat(dataLength) { out.writeInt(data[it]) }
        destination.position += length
        return length
    }
}
