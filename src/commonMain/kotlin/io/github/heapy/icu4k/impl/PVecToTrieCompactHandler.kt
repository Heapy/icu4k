// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2009, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

class PVecToTrieCompactHandler : PropsVectors.CompactHandler {
    lateinit var builder: IntTrieBuilder
    var initialValue = 0

    override fun setRowIndexForErrorValue(rowIndex: Int) = Unit
    override fun setRowIndexForInitialValue(rowIndex: Int) { initialValue = rowIndex }
    override fun setRowIndexForRange(start: Int, end: Int, rowIndex: Int) {
        builder.setRange(start, end + 1, rowIndex, true)
    }

    override fun startRealValues(rowIndex: Int) {
        if (rowIndex > 0xffff) throw IndexOutOfBoundsException()
        builder = IntTrieBuilder(null, 100000, initialValue, initialValue, false)
    }
}
