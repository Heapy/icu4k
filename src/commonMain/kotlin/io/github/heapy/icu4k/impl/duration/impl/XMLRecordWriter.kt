// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

import io.github.heapy.icu4k.lang.UCharacter

interface RecordWriter {
    fun open(title: String): Boolean
    fun close(): Boolean
    fun bool(name: String, value: Boolean)
    fun boolArray(name: String, values: BooleanArray?)
    fun character(name: String, value: Char)
    fun characterArray(name: String, values: CharArray?)
    fun namedIndex(name: String, names: Array<String>, value: Int)
    fun namedIndexArray(name: String, names: Array<String>, values: IntArray?)
    fun string(name: String, value: String?)
    fun stringArray(name: String, values: Array<out String?>?)
    fun stringTable(name: String, values: Array<out Array<out String?>?>?)
}

class XMLRecordWriter(private val output: Appendable, private val flushOutput: () -> Unit = {}) : RecordWriter {
    private val stack = mutableListOf<String>()

    private fun line(text: String) {
        output.append('\n')
        repeat(stack.size) { output.append("    ") }
        output.append(text)
    }

    override fun open(title: String): Boolean {
        line("<$title>")
        stack.add(title)
        return true
    }

    override fun close(): Boolean {
        if (stack.isEmpty()) return false
        val title = stack.removeAt(stack.lastIndex)
        line("</$title>")
        return true
    }

    fun flush() = flushOutput()

    private fun element(name: String, value: String?) {
        if (value != null) line("<$name>$value</$name>")
    }

    override fun bool(name: String, value: Boolean) = element(name, value.toString())
    override fun boolArray(name: String, values: BooleanArray?) =
        stringArray(name, values?.let { Array(it.size) { i -> it[i].toString() } })

    override fun character(name: String, value: Char) {
        if (value != '\uffff') element(name, escaped(value))
    }

    override fun characterArray(name: String, values: CharArray?) =
        stringArray(name, values?.let { Array(it.size) { i -> if (it[i] == '\uffff') null else escaped(it[i]) } })

    override fun namedIndex(name: String, names: Array<String>, value: Int) {
        if (value >= 0) element(name, names[value])
    }

    override fun namedIndexArray(name: String, names: Array<String>, values: IntArray?) =
        stringArray(name, values?.let { Array(it.size) { i -> if (it[i] < 0) null else names[it[i]] } })

    override fun string(name: String, value: String?) = element(name, normalize(value))

    override fun stringArray(name: String, values: Array<out String?>?) {
        if (values == null) return
        open(name + "List")
        for (value in values) element(name, normalize(value) ?: "Null")
        close()
    }

    override fun stringTable(name: String, values: Array<out Array<out String?>?>?) {
        if (values == null) return
        open(name + "Table")
        for (row in values) {
            if (row == null) element(name + "List", "Null") else stringArray(name, row)
        }
        close()
    }

    companion object {
        private fun escaped(ch: Char): String = when (ch) {
            '<' -> "&lt;"
            '&' -> "&amp;"
            else -> ch.toString()
        }

        fun normalize(str: String?): String? {
            if (str == null) return null
            return buildString {
                var space = false
                for (ch in str) {
                    if (UCharacter.isWhitespace(ch.code)) {
                        if (!space) append(' ')
                        space = true
                    } else {
                        if (ch == '<' || ch == '&') append(escaped(ch)) else append(ch)
                        space = false
                    }
                }
            }
        }
    }
}
