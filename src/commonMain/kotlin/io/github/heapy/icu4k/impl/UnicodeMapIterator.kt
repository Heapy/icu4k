// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2012, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.text.UTF16

/** Mixed iteration consumes the next code point or the unvisited suffix of its run. */
class UnicodeMapIterator<T>(private var map: UnicodeMap<T> = UnicodeMap()) {
    @kotlin.jvm.JvmField var codepoint: Int = 0
    @kotlin.jvm.JvmField var codepointEnd: Int = 0
    @kotlin.jvm.JvmField var string: String? = null
    @kotlin.jvm.JvmField var value: T? = null
    private var range = 0
    private var nextElement = 0
    private var endElement = -1
    private var strings = map.getNonRangeStrings()?.iterator()

    fun reset(set: UnicodeMap<T>) {
        map = set
        reset()
    }

    fun reset(): UnicodeMapIterator<T> = apply {
        nextElement = 0
        endElement = -1
        range = 0
        value = null
        string = null
        strings = map.getNonRangeStrings()?.iterator()
    }

    fun next(): Boolean = advance(false)
    fun nextRange(): Boolean = advance(true)

    private fun advance(wholeRun: Boolean): Boolean {
        while (nextElement > endElement) {
            if (range == map.getRangeCount()) {
                val keys = strings ?: return false
                if (!keys.hasNext()) return false
                val key = keys.next()
                codepoint = IS_STRING
                codepointEnd = IS_STRING
                string = key
                value = map[key]
                return true
            }
            val i = range++
            val current = map.getRangeValue(i) ?: continue
            value = current
            nextElement = map.getRangeStart(i)
            endElement = map.getRangeEnd(i)
        }
        codepoint = nextElement
        codepointEnd = if (wholeRun) endElement else nextElement
        nextElement = codepointEnd + 1
        return true
    }

    fun getString(): String? = if (codepoint == IS_STRING) string else UTF16.valueOf(codepoint)

    companion object { const val IS_STRING = -1 }
}
