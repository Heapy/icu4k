// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2015, Google Inc, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

/** Lexicographic order with independent control of how a proper prefix compares. */
class IterableComparator<T>(
    private val comparator: Comparator<in T>? = null,
    shorterFirst: Boolean = true,
) : Comparator<Iterable<T>?> {
    private val lengthOrder = if (shorterFirst) 1 else -1

    @Suppress("UNCHECKED_CAST")
    override fun compare(a: Iterable<T>?, b: Iterable<T>?): Int {
        if (a == null) return if (b == null) 0 else -lengthOrder
        if (b == null) return lengthOrder
        val left = a.iterator()
        val right = b.iterator()
        while (left.hasNext()) {
            if (!right.hasNext()) return lengthOrder
            val x = left.next()
            val y = right.next()
            val result = comparator?.compare(x, y) ?: (x as Comparable<T>).compareTo(y)
            if (result != 0) return result
        }
        return if (right.hasNext()) -lengthOrder else 0
    }

    companion object {
        private val natural = IterableComparator<Any?>()
        fun <T> compareIterables(a: Iterable<T>?, b: Iterable<T>?): Int = natural.compare(a, b)
    }
}
