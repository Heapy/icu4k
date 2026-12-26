// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

/** Static and initially assigned dynamic windows in the Standard Compression Scheme for Unicode. */
internal object SCSU {
    val STATIC = intArrayOf(0, 0x80, 0x100, 0x300, 0x2000, 0x2080, 0x2100, 0x3000)
    val INITIAL = intArrayOf(0x80, 0xc0, 0x400, 0x600, 0x900, 0x3040, 0x30a0, 0xff00)
    val FIXED = intArrayOf(0xc0, 0x250, 0x370, 0x530, 0x3040, 0x30a0, 0xff60)
    const val GAP = 0xac00

    fun direct(c: Int): Boolean = c in 0x20..0x7f || c == 0 || c == 9 || c == 10 || c == 13

    fun offset(index: Int): Int = when (index) {
        in 1..0x67 -> index shl 7
        in 0x68..0xa7 -> (index shl 7) + GAP
        in 0xf9..0xff -> FIXED[index - 0xf9]
        else -> 0
    }
}
