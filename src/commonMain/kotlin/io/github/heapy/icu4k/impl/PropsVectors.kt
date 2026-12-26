// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2011, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

/** Masked property vectors over disjoint code point ranges, with two extra default rows. */
class PropsVectors(private val numOfColumns: Int) {
    companion object {
        const val FIRST_SPECIAL_CP = 0x110000
        const val INITIAL_VALUE_CP = FIRST_SPECIAL_CP
        const val ERROR_VALUE_CP = 0x110001
        const val MAX_CP = ERROR_VALUE_CP
        const val INITIAL_ROWS = 1 shl 12
        const val MEDIUM_ROWS = 1 shl 16
        const val MAX_ROWS = MAX_CP + 1
    }

    interface CompactHandler {
        fun setRowIndexForRange(start: Int, end: Int, rowIndex: Int)
        fun setRowIndexForInitialValue(rowIndex: Int)
        fun setRowIndexForErrorValue(rowIndex: Int)
        fun startRealValues(rowIndex: Int)
    }

    private val width = numOfColumns + 2
    private var data: IntArray
    private var rows = 3
    private var last = 0
    private var compacted = false

    init {
        require(numOfColumns >= 1) { "numOfColumns need to be no less than 1; but it is $numOfColumns" }
        data = IntArray(INITIAL_ROWS * width)
        data[1] = FIRST_SPECIAL_CP
        data[width] = INITIAL_VALUE_CP
        data[width + 1] = ERROR_VALUE_CP
        data[2 * width] = ERROR_VALUE_CP
        data[2 * width + 1] = ERROR_VALUE_CP + 1
    }

    private fun findRow(cp: Int): Int {
        if (cp >= data[last]) {
            if (cp < data[last + 1]) return last
            if (cp < data[last + width + 1]) {
                last += width
                return last
            }
        }
        var lo = 0
        var hi = rows
        while (hi > lo + 1) {
            val mid = (lo + hi) ushr 1
            if (cp < data[mid * width]) hi = mid else lo = mid
        }
        last = lo * width
        return last
    }

    /** Replace only the masked bits on the inclusive interval from [start] to [end]. */
    fun setValue(start: Int, end: Int, column: Int, value: Int, mask: Int) {
        require(start in 0..end && end <= MAX_CP && column in 0 until numOfColumns)
        check(!compacted) { "Shouldn't be called aftercompact()!" }
        val slot = column + 2
        val bits = value and mask
        var a = findRow(start)
        var b = findRow(end)
        val splitStart = start != data[a] && bits != (data[a + slot] and mask)
        val splitEnd = end + 1 != data[b + 1] && bits != (data[b + slot] and mask)
        if (splitStart || splitEnd) {
            val extra = if (splitStart && splitEnd) 2 else 1
            val used = rows * width
            if ((rows + extra) * width > data.size) {
                val newSize = if (rows < MEDIUM_ROWS - 1) MEDIUM_ROWS else MAX_ROWS
                data = data.copyOf(newSize * width)
            }
            data.copyInto(data, b + (1 + extra) * width, b + width, used)
            rows += extra
            if (splitStart) {
                data.copyInto(data, a + width, a, b + width)
                b += width
                data[a + 1] = start
                a += width
                data[a] = start
            }
            if (splitEnd) {
                data.copyInto(data, b + width, b, b + width)
                data[b + 1] = end + 1
                data[b + width] = end + 1
            }
        }
        last = b
        for (i in a + slot..b + slot step width) data[i] = (data[i] and mask.inv()) or bits
    }

    fun getValue(c: Int, column: Int): Int =
        if (compacted || c !in 0..MAX_CP || column !in 0 until numOfColumns) 0
        else data[findRow(c) + 2 + column]

    private fun row(index: Int): Int {
        check(!compacted) { "Illegal Invocation of the method after compact()" }
        require(index in 0..rows) { "rowIndex out of bound!" }
        if (index * width >= data.size) throw IndexOutOfBoundsException()
        return index * width
    }

    fun getRow(rowIndex: Int): IntArray {
        val pos = row(rowIndex)
        return data.copyOfRange(pos + 2, pos + width)
    }

    fun getRowStart(rowIndex: Int): Int = data[row(rowIndex)]
    fun getRowEnd(rowIndex: Int): Int = data[row(rowIndex) + 1] - 1

    private fun compareRows(a: Int, b: Int): Int {
        for (i in 2 until width) {
            val cmp = data[a + i].compareTo(data[b + i])
            if (cmp != 0) return cmp
        }
        return data[a].compareTo(data[b])
    }

    /** Sort by column values, deduplicate identical vectors, then emit ranges with flat array offsets. */
    fun compact(compactor: CompactHandler) {
        if (compacted) return
        compacted = true
        val order = Array(rows) { it * width }
        order.sortWith(Comparator(::compareRows))
        val offsets = IntArray(rows)
        var count = 0
        for ((i, pos) in order.withIndex()) {
            if (i == 0 || !TrieBuilder.equal(data, pos + 2, order[i - 1] + 2, numOfColumns)) {
                count += numOfColumns
            }
            val offset = count - numOfColumns
            offsets[i] = offset
            when (data[pos]) {
                INITIAL_VALUE_CP -> compactor.setRowIndexForInitialValue(offset)
                ERROR_VALUE_CP -> compactor.setRowIndexForErrorValue(offset)
            }
        }
        compactor.startRealValues(count)
        val unique = IntArray(count)
        for ((i, pos) in order.withIndex()) {
            val offset = offsets[i]
            if (i == 0 || offsets[i - 1] != offset) data.copyInto(unique, offset, pos + 2, pos + width)
            if (data[pos] < FIRST_SPECIAL_CP) {
                compactor.setRowIndexForRange(data[pos], data[pos + 1] - 1, offset)
            }
        }
        data = unique
        rows = count / numOfColumns
    }

    private fun requireCompacted() {
        check(compacted) { "Illegal Invocation of the method before compact()" }
    }

    fun getCompactedArray(): IntArray { requireCompacted(); return data }
    fun getCompactedRows(): Int { requireCompacted(); return rows }
    fun getCompactedColumns(): Int { requireCompacted(); return numOfColumns }

    fun compactToTrieWithRowIndexes(): IntTrie {
        val handler = PVecToTrieCompactHandler()
        compact(handler)
        val builder = handler.builder
        val zero = BooleanArray(1)
        return builder.serialize({ start, offset ->
            var cp = start
            var value = 0
            while (cp < start + 0x400) {
                val row = builder.getValue(cp, zero)
                if (zero[0]) cp += TrieBuilder.DATA_BLOCK_LENGTH
                else if (row != handler.initialValue) {
                    value = offset
                    break
                } else cp++
            }
            value
        }, { it })
    }
}
