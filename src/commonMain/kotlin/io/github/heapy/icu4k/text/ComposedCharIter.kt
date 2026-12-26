// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

/** Legacy enumeration of BMP characters with canonical or compatibility decompositions. */
@Deprecated("Use Normalizer2.getDecomposition for full Unicode coverage")
class ComposedCharIter @Suppress("UNUSED_PARAMETER") constructor(compat: Boolean, options: Int) {
    constructor() : this(false, 0)

    private val normalizer = if (compat) Normalizer2.getNFKCInstance() else Normalizer2.getNFCInstance()
    private var current = 0
    private var next = Normalizer.DONE
    private var decomposition: String? = null

    fun hasNext(): Boolean {
        if (next != Normalizer.DONE) return true
        // ICU exposes the prefetched decomposition even before next() consumes the character.
        decomposition = null
        for (c in current + 1 until DONE.code) {
            decomposition = normalizer.getDecomposition(c) ?: continue
            next = c
            return true
        }
        return false
    }

    fun next(): Char {
        hasNext()
        current = next
        next = Normalizer.DONE
        return current.toChar()
    }

    fun decomposition(): String = decomposition.orEmpty()

    companion object {
        const val DONE: Char = '\uffff'
    }
}
