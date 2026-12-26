// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

import io.github.heapy.icu4k.lang.UCharacter

interface RecordReader {
    fun open(title: String): Boolean
    fun close(): Boolean
    fun bool(name: String): Boolean
    fun boolArray(name: String): BooleanArray?
    fun character(name: String): Char
    fun characterArray(name: String): CharArray?
    fun namedIndex(name: String, names: Array<String>): Int
    fun namedIndexArray(name: String, names: Array<String>): IntArray?
    fun string(name: String): String?
    fun stringArray(name: String): Array<String?>?
    fun stringTable(name: String): Array<Array<String?>>?
}

/** Cursor for ICU's ordered duration record format. Only the five predefined entities and numbers are decoded. */
class XMLRecordReader(private val input: CharSequence) : RecordReader {
    private var cursor = 0
    private val stack = mutableListOf<String>()

    private fun skipSpace() {
        while (cursor < input.length && UCharacter.isWhitespace(input[cursor].code)) cursor++
    }

    init {
        skipSpace()
        if (input.startsWith("<?xml", cursor)) skipThrough("?>")
        skipSpace()
        while (input.startsWith("<!--", cursor)) {
            skipThrough("-->")
            skipSpace()
        }
    }

    private fun skipThrough(end: String) {
        val index = input.indexOf(end, cursor)
        require(index >= 0) { "Unterminated XML header" }
        cursor = index + end.length
    }

    private fun match(tag: String): Boolean {
        skipSpace()
        if (!input.startsWith("<$tag>", cursor)) return false
        cursor += tag.length + 2
        return true
    }

    override fun open(title: String): Boolean {
        if (!match(title)) return false
        stack.add(title)
        return true
    }

    override fun close(): Boolean {
        if (stack.isEmpty() || !match("/" + stack.last())) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    override fun bool(name: String): Boolean = string(name) == "true"
    override fun boolArray(name: String): BooleanArray? =
        stringArray(name)?.let { values -> BooleanArray(values.size) { values[it] == "true" } }
    override fun character(name: String): Char = string(name)?.first() ?: '\uffff'
    override fun characterArray(name: String): CharArray? =
        stringArray(name)?.let { values -> CharArray(values.size) { values[it]?.first() ?: '\uffff' } }
    override fun namedIndex(name: String, names: Array<String>): Int =
        string(name)?.let { names.indexOf(it) } ?: -1
    override fun namedIndexArray(name: String, names: Array<String>): IntArray? =
        stringArray(name)?.let { values -> IntArray(values.size) { i -> values[i]?.let(names::indexOf) ?: -1 } }

    override fun string(name: String): String? {
        if (!match(name)) return null
        val result = StringBuilder()
        var space = false
        while (cursor < input.length && input[cursor] != '<') {
            val next = input[cursor++]
            val c = if (next == '&') entity() ?: continue else next
            if (UCharacter.isWhitespace(c.code)) {
                if (!space) result.append(' ')
                space = true
            } else {
                result.append(c)
                space = false
            }
        }
        return if (match("/$name")) result.toString() else null
    }

    private fun entity(): Char? {
        val end = input.indexOf(';', cursor)
        require(end >= 0) { "Unterminated character reference" }
        val value = input.substring(cursor, end)
        cursor = end + 1
        return when (value) {
            "lt" -> '<'
            "gt" -> '>'
            "amp" -> '&'
            "quot" -> '"'
            "apos" -> '\''
            else -> when {
                value.startsWith("#x") -> value.substring(2).toInt(16).toChar()
                value.startsWith('#') -> value.substring(1).toInt().toChar()
                else -> null
            }
        }
    }

    override fun stringArray(name: String): Array<String?>? {
        if (!match(name + "List")) return null
        val result = mutableListOf<String?>()
        while (true) {
            val item = string(name) ?: break
            result.add(item.takeUnless { it == "Null" })
        }
        return if (match("/" + name + "List")) result.toTypedArray() else null
    }

    override fun stringTable(name: String): Array<Array<String?>>? {
        if (!match(name + "Table")) return null
        val result = mutableListOf<Array<String?>>()
        while (true) result.add(stringArray(name) ?: break)
        return if (match("/" + name + "Table")) result.toTypedArray() else null
    }
}
