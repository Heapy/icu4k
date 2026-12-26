// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2002-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

/** The three bits select left-only, shared and right-only elements, respectively. */
object SortedSetRelation {
    const val A_NOT_B = 4
    const val A_AND_B = 2
    const val B_NOT_A = 1
    const val ANY = A_NOT_B or A_AND_B or B_NOT_A
    const val CONTAINS = A_NOT_B or A_AND_B
    const val DISJOINT = A_NOT_B or B_NOT_A
    const val ISCONTAINED = A_AND_B or B_NOT_A
    const val NO_B = A_NOT_B
    const val EQUALS = A_AND_B
    const val NO_A = B_NOT_A
    const val NONE = 0

    const val ADDALL = ANY
    const val A = CONTAINS
    const val COMPLEMENTALL = DISJOINT
    const val B = ISCONTAINED
    const val REMOVEALL = NO_B
    const val RETAINALL = EQUALS
    const val B_REMOVEALL = NO_A

    fun <T> hasRelation(a: Set<T>, allow: Int, b: Set<T>): Boolean = when (allow) {
        ANY -> true
        CONTAINS -> a.size >= b.size && a.containsAll(b)
        ISCONTAINED -> a.size <= b.size && b.containsAll(a)
        DISJOINT -> if (a.size <= b.size) a.none { it in b } else b.none { it in a }
        NO_B -> b.isEmpty()
        EQUALS -> a == b
        NO_A -> a.isEmpty()
        NONE -> a.isEmpty() && b.isEmpty()
        else -> throw IllegalArgumentException("Relation $allow out of range")
    }

    /** Updates [a] in place. A sorted input set retains its comparator. */
    fun <T> doOperation(a: MutableSet<T>, relation: Int, b: Set<T>): MutableSet<T> = a.apply {
        when (relation) {
            ADDALL -> addAll(b)
            A -> Unit
            B -> if (a !== b) {
                clear()
                addAll(b)
            }
            REMOVEALL -> if (a === b) clear() else removeAll(b)
            RETAINALL -> retainAll(b)
            COMPLEMENTALL, B_REMOVEALL -> {
                val additions = b.filterNot { it in a }
                if (relation == B_REMOVEALL || a === b) clear() else removeAll(b)
                addAll(additions)
            }
            NONE -> clear()
            else -> throw IllegalArgumentException("Relation $relation out of range")
        }
    }
}
