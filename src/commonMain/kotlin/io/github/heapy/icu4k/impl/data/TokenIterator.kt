// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2004-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.data

import io.github.heapy.icu4k.impl.PatternProps
import io.github.heapy.icu4k.impl.Utility
import io.github.heapy.icu4k.text.UTF16

/** Tokens separated by Pattern_White_Space, with ICU escapes, paired quotes and line comments. */
class TokenIterator(private val reader: ResourceReader) {
    private var line: String? = null
    private var done = false
    private var position = 0
    private var lastPosition = -1
    private val token = StringBuilder()

    fun getLineNumber(): Int = reader.getLineNumber()
    fun describePosition(): String = "${reader.describePosition()}:${lastPosition + 1}"

    fun next(): String? {
        if (done) return null
        while (true) {
            if (line == null) {
                line = reader.readLineSkippingComments()
                position = 0
            }
            val source = line
            if (source == null) {
                done = true
                return null
            }
            lastPosition = position
            val start = PatternProps.skipWhiteSpace(source, position)
            if (start == source.length || source[start] == '#') {
                line = null
                continue
            }
            val quote = source[start].takeIf { it == '"' || it == '\'' }
            position = if (quote == null) start else start + 1
            token.clear()
            while (position < source.length) {
                val c = source[position]
                when {
                    c == '\\' -> {
                        val escape = Utility.unescapeAndLengthAt(source, position + 1)
                        if (escape < 0) throw RuntimeException("Invalid escape at ${reader.describePosition()}:$position")
                        UTF16.append(token, Utility.cpFromCodePointAndLength(escape))
                        position += 1 + Utility.lengthFromCodePointAndLength(escape)
                    }
                    c == quote || quote == null && PatternProps.isWhiteSpace(c.code) -> {
                        position++
                        return token.toString()
                    }
                    quote == null && c == '#' -> return token.toString()
                    else -> {
                        token.append(c)
                        position++
                    }
                }
            }
            if (quote != null) throw RuntimeException("Unterminated quote at ${reader.describePosition()}:$start")
            return token.toString()
        }
    }
}
