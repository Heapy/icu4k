// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import kotlin.math.abs

/** Base storage for the original ICU folded trie format. */
open class TrieBuilder protected constructor() {
    fun interface DataManipulate {
        fun getFoldedValue(start: Int, offset: Int): Int
    }

    protected val index = IntArray(MAX_INDEX_LENGTH)
    protected var indexLength = MAX_INDEX_LENGTH
    protected var dataCapacity = 0
    protected var dataLength = 0
    protected var latin1Linear = false
    protected var compacted = false
    protected val blockMap = IntArray(MAX_INDEX_LENGTH + 1 + SURROGATE_BLOCKS)

    protected constructor(other: TrieBuilder) : this() {
        indexLength = other.indexLength
        other.index.copyInto(index, endIndex = indexLength)
        dataCapacity = other.dataCapacity
        dataLength = other.dataLength
        other.blockMap.copyInto(blockMap)
        latin1Linear = other.latin1Linear
        compacted = other.compacted
    }

    fun isInZeroBlock(ch: Int): Boolean = compacted || ch !in 0..0x10ffff || index[ch ushr SHIFT] == 0

    protected fun findUnusedBlocks() {
        // ICU marks unreferenced blocks with the positive sentinel 0xff.
        blockMap.fill(0xff)
        repeat(indexLength) { blockMap[abs(index[it]) ushr SHIFT] = 0 }
        blockMap[0] = 0
    }

    protected fun sameIndexBlock(limit: Int, other: Int): Int {
        var offset = BMP_INDEX_LENGTH
        while (offset < limit) {
            if (equal(index, offset, other, SURROGATE_BLOCKS)) return offset
            offset += SURROGATE_BLOCKS
        }
        return limit
    }

    companion object {
        const val DATA_BLOCK_LENGTH = 32
        internal const val SHIFT = 5
        internal const val MASK = DATA_BLOCK_LENGTH - 1
        internal const val INDEX_SHIFT = 2
        internal const val MAX_INDEX_LENGTH = 0x110000 ushr SHIFT
        internal const val MAX_DATA_LENGTH = 0x10000 shl INDEX_SHIFT
        internal const val BMP_INDEX_LENGTH = 0x10000 ushr SHIFT
        internal const val SURROGATE_BLOCKS = 0x400 ushr SHIFT
        internal const val GRANULARITY = 1 shl INDEX_SHIFT

        internal fun equal(array: IntArray, left: Int, right: Int, length: Int): Boolean {
            for (i in 0 until length) if (array[left + i] != array[right + i]) return false
            return true
        }
    }
}
