// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.text.UTF16
import io.github.heapy.icu4k.text.UnicodeSet

/** Tokenize on a set of Unicode code points, optionally returning runs of delimiters. */
class StringTokenizer private constructor(
    private val source: String, private var delimiters: UnicodeSet, private val returnDelimiters: Boolean,
    private val coalesceDelimiters: Boolean, optimize: Boolean,
) : Enumeration<String> {
    private var ascii = if (optimize) asciiTable(delimiters) else null
    private var position = when {
        source.isEmpty() -> -1
        returnDelimiters -> 0
        else -> find(0, false)
    }
    private var boundaries = IntArray(0)
    private var cursor = 0
    private var limit = 0

    constructor(str: String) : this(str, DEFAULT, false, false, false)

    constructor(
        str: String, delim: UnicodeSet?, returnDelimiters: Boolean = false, coalesceDelimiters: Boolean = false,
    ) : this(str, delim ?: UnicodeSet.EMPTY, returnDelimiters, coalesceDelimiters, false)

    constructor(
        str: String, delim: String?, returnDelimiters: Boolean = false, coalesceDelimiters: Boolean = false,
    ) : this(str, asSet(delim), returnDelimiters, coalesceDelimiters, true)

    fun hasMoreTokens(): Boolean = position >= 0
    override fun hasMoreElements(): Boolean = hasMoreTokens()
    override fun nextElement(): String = nextToken()

    private fun isDelimiter(cp: Int): Boolean {
        val table = ascii ?: return delimiters.contains(cp)
        return cp < table.size && table[cp]
    }

    private fun find(start: Int, wantDelimiter: Boolean): Int {
        var i = start
        while (i in source.indices) {
            val cp = UTF16.charAt(source, i)
            if (isDelimiter(cp) == wantDelimiter) return i
            // A cached boundary may start at the trailing unit of a supplementary delimiter.
            i++
        }
        return -1
    }

    private fun advance(counting: Boolean): Int {
        val start = position
        val cp = UTF16.charAt(source, start)
        val end = when {
            !returnDelimiters || !isDelimiter(cp) -> find(start, true)
            coalesceDelimiters -> find(start, false)
            // ICU4J's cached enumeration uses one UTF-16 unit per returned delimiter.
            counting -> start + 1
            else -> start + UTF16.getCharCount(cp)
        }
        position = when {
            end < 0 || end == source.length -> -1
            returnDelimiters -> end
            else -> find(end, false)
        }
        return if (end < 0) source.length else end
    }

    fun nextToken(): String {
        if (!hasMoreTokens()) throw NoSuchElementException("No more tokens in String")
        val start = position
        val end = if (cursor < limit) {
            val result = boundaries[cursor + 1]
            cursor += 2
            position = if (cursor < limit) boundaries[cursor] else -1
            result
        } else advance(false)
        return source.substring(start, end)
    }

    fun nextToken(delim: String?): String = nextToken(asSet(delim))

    fun nextToken(delim: UnicodeSet?): String {
        delimiters = delim ?: UnicodeSet.EMPTY
        ascii = asciiTable(delimiters)
        cursor = 0
        limit = 0
        if (!returnDelimiters) position = find(position, false)
        return nextToken()
    }

    /** Cache unconsumed token boundaries without allocating substrings. */
    fun countTokens(): Int {
        if (!hasMoreTokens()) return 0
        if (cursor < limit) return (limit - cursor) / 2
        cursor = 0
        limit = 0
        while (hasMoreTokens()) {
            if (limit == boundaries.size) boundaries = boundaries.copyOf(maxOf(16, 2 * limit))
            boundaries[limit++] = position
            boundaries[limit++] = advance(true)
        }
        position = boundaries[0]
        return limit / 2
    }

    private companion object {
        val DEFAULT = UnicodeSet(9, 10, 12, 13, 32, 32).freeze()

        fun asSet(s: String?): UnicodeSet = if (s.isNullOrEmpty()) UnicodeSet.EMPTY else UnicodeSet().addAll(s)

        fun asciiTable(set: UnicodeSet): BooleanArray? {
            if (set.size() == 0) return BooleanArray(0)
            val last = set.getRangeCount() - 1
            if (last < 0) throw IndexOutOfBoundsException()
            val max = set.getRangeEnd(last)
            return if (max < 127) BooleanArray(max + 1) { set.contains(it) } else null
        }
    }
}
