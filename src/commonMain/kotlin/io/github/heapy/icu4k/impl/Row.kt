// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2002-2014, Google, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.util.Freezable

/** Typed rows sort by arity, then by the first unequal column, with null before all values. */
@Suppress("UNCHECKED_CAST")
sealed class Row<A, B, C, D, E> protected constructor(private val items: Array<Any?>) :
    Comparable<Row<*, *, *, *, *>>, Freezable<Row<A, B, C, D, E>> {
    private var frozen = false

    class R2<A, B>(a: A, b: B) : Row<A, B, B, B, B>(arrayOf(a, b)) {
        override fun cloneAsThawed() = R2(get0(), get1())
    }
    class R3<A, B, C>(a: A, b: B, c: C) : Row<A, B, C, C, C>(arrayOf(a, b, c)) {
        override fun cloneAsThawed() = R3(get0(), get1(), get2())
    }
    class R4<A, B, C, D>(a: A, b: B, c: C, d: D) : Row<A, B, C, D, D>(arrayOf(a, b, c, d)) {
        override fun cloneAsThawed() = R4(get0(), get1(), get2(), get3())
    }
    class R5<A, B, C, D, E>(a: A, b: B, c: C, d: D, e: E) : Row<A, B, C, D, E>(arrayOf(a, b, c, d, e)) {
        override fun cloneAsThawed() = R5(get0(), get1(), get2(), get3(), get4())
    }

    private fun set(index: Int, item: Any?): Row<A, B, C, D, E> = apply {
        if (frozen) throw UnsupportedOperationException("Attempt to modify frozen object")
        if (index >= items.size) throw IndexOutOfBoundsException("Column $index out of range")
        items[index] = item
    }

    private fun column(index: Int): Any? {
        if (index >= items.size) throw IndexOutOfBoundsException("Column $index out of range")
        return items[index]
    }

    fun get0(): A = column(0) as A
    fun get1(): B = column(1) as B
    fun get2(): C = column(2) as C
    fun get3(): D = column(3) as D
    fun get4(): E = column(4) as E
    fun set0(item: A) = set(0, item)
    fun set1(item: B) = set(1, item)
    fun set2(item: C) = set(2, item)
    fun set3(item: D) = set(3, item)
    fun set4(item: E) = set(4, item)

    override fun compareTo(other: Row<*, *, *, *, *>): Int {
        if (items.size != other.items.size) return items.size - other.items.size
        for (i in items.indices) {
            val a = items[i]
            val b = other.items[i]
            val comparison = when {
                a == null -> if (b == null) 0 else -1
                b == null -> 1
                else -> (a as Comparable<Any>).compareTo(b)
            }
            if (comparison != 0) return comparison
        }
        return 0
    }

    override fun equals(other: Any?) = other is Row<*, *, *, *, *> && items.contentEquals(other.items)
    override fun hashCode() = items.fold(items.size) { hash, item -> 37 * hash + item.hashCode() }
    override fun toString() = items.joinToString(", ", "[", "]")
    override fun isFrozen() = frozen
    override fun freeze(): Row<A, B, C, D, E> = apply { frozen = true }
    fun clone(): Row<A, B, C, D, E> = if (frozen) this else cloneAsThawed()

    companion object {
        fun <A, B> of(a: A, b: B) = R2(a, b)
        fun <A, B, C> of(a: A, b: B, c: C) = R3(a, b, c)
        fun <A, B, C, D> of(a: A, b: B, c: C, d: D) = R4(a, b, c, d)
        fun <A, B, C, D, E> of(a: A, b: B, c: C, d: D, e: E) = R5(a, b, c, d, e)
    }
}
