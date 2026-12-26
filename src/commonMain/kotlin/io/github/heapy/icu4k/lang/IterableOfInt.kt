// © 2025 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

/** An iterable with a primitive iterator on every target. */
fun interface IterableOfInt : Iterable<Int> {
    override fun iterator(): IntIterator
}

internal class UnicodeCodePoints(private val scalarValues: Boolean) : IterableOfInt {
    override fun iterator(): IntIterator = object : IntIterator() {
        private var next = 0
        override fun hasNext(): Boolean = next <= 0x10ffff
        override fun nextInt(): Int {
            if (!hasNext()) throw NoSuchElementException()
            val cp = next++
            if (scalarValues && next == 0xd800) next = 0xe000
            return cp
        }
    }
}
