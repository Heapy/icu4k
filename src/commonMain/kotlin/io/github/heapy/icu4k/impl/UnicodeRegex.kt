// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2009-2015, Google, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.charset.CharsetICU
import io.github.heapy.icu4k.text.ParsePosition
import io.github.heapy.icu4k.text.StringTransform
import io.github.heapy.icu4k.text.SymbolTable
import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.util.Freezable

/** Expands ICU UnicodeSet syntax inside regular expressions and assembles named BNF fragments. */
class UnicodeRegex : Freezable<UnicodeRegex>, StringTransform {
    private var symbols: SymbolTable? = null
    private var comment: String? = "#"
    private var infix = "="
    private var lineSeparator = "\n"

    fun getSymbolTable(): SymbolTable? = symbols
    fun setSymbolTable(symbolTable: SymbolTable?): UnicodeRegex = apply { symbols = symbolTable }
    fun getBnfCommentString(): String? = comment
    fun setBnfCommentString(value: String?) { comment = value }
    fun getBnfVariableInfix(): String = infix
    fun setBnfVariableInfix(value: String) { infix = value }
    fun getBnfLineSeparator(): String = lineSeparator
    fun setBnfLineSeparator(value: String) { lineSeparator = value }

    override fun transform(source: String): String = buildString {
        val set = UnicodeSet()
        val pos = ParsePosition(0)
        var quoted = false
        var i = 0
        while (i < source.length) {
            val c = source[i]
            when {
                quoted -> {
                    if (c == 'E' && source[i - 1] == '\\') quoted = false
                    append(c)
                }
                (c == '[' || c == '\\') && UnicodeSet.resemblesPattern(source, i) -> {
                    try {
                        pos.index = i
                        set.clear().applyPattern(source, pos, symbols, 0)
                        // Clear the cached input pattern and emit the expanded ranges.
                        val pattern = set.complement().complement().toPattern(false)
                        append(if ("\\U" in pattern) supplementary.replace(pattern) {
                            "\\x{${it.groupValues[1]}}"
                        } else pattern)
                        check(pos.index > i)
                        i = pos.index
                        continue
                    } catch (e: Exception) {
                        throw IllegalArgumentException("Error in $source", e)
                    }
                }
                c == '\\' && i + 1 < source.length -> {
                    val escaped = source[++i]
                    append(c).append(escaped)
                    quoted = escaped == 'Q'
                }
                else -> append(c)
            }
            i++
        }
    }

    fun compileBnf(bnfLines: String): String = compileBnf(bnfLines.lines())

    fun compileBnf(lines: List<String>): String {
        val definitions = parseDefinitions(lines)
        val names = definitions.keys.sortedWith(compareByDescending<String> { it.length }.thenBy { it })
        val roots = names.toMutableSet()
        // ICU substitutes longer variable names before their prefixes in two passes.
        repeat(2) {
            for (name in names) {
                val definition = definitions.getValue(name)
                for (other in names) if (name != other) {
                    val original = definitions.getValue(other)
                    val expanded = original.replace(name, definition)
                    if (expanded != original) {
                        roots.remove(name)
                        definitions[other] = expanded
                    }
                }
            }
        }
        require(roots.size == 1) { "Not a single root: $roots" }
        return definitions.getValue(roots.first())
    }

    private fun parseDefinitions(lines: List<String>): MutableMap<String, String> {
        val variables = mutableMapOf<String, String>()
        var variable: String? = null
        val definition = StringBuilder()
        for ((i, original) in lines.withIndex()) {
            var line = original.removePrefix("\ufeff")
            comment?.let { line = line.substringBefore(it) }
            val trimmed = line.trim { it <= ' ' }
            if (trimmed.isEmpty()) continue
            val terminated = trimmed.endsWith(';')
            val part = if (terminated) line.substringBeforeLast(';') else line
            val split = part.indexOf(infix)
            if (split >= 0) {
                require(variable == null) { "Missing ';' before ${i + 1}) $line" }
                variable = part.substring(0, split).trim { it <= ' ' }
                require(variable !in variables) { "Duplicate variable definition in $line" }
                definition.append(part.substring(split + infix.length).trim { it <= ' ' })
            } else {
                require(variable != null) { "Missing '=' at ${i + 1}) $line" }
                definition.append(lineSeparator).append(part)
            }
            if (terminated) {
                variables[variable] = definition.toString()
                variable = null
                definition.clear()
            }
        }
        require(variable == null) { "Missing ';' at end" }
        return variables
    }

    override fun cloneAsThawed(): UnicodeRegex = UnicodeRegex().also {
        it.symbols = symbols
        it.comment = comment
        it.infix = infix
        it.lineSeparator = lineSeparator
    }

    // ICU treats the transformer itself as stateless even when its BNF configuration changes.
    override fun freeze(): UnicodeRegex = this
    override fun isFrozen(): Boolean = true

    companion object {
        private val supplementary = Regex("""\\U00([0-9a-fA-F]{6})""")
        private val standard = UnicodeRegex()

        fun fix(regex: String): String = standard.transform(regex)
        fun compile(regex: String, options: Set<RegexOption> = emptySet()): Regex = Regex(fix(regex), options)

        fun appendLines(result: MutableList<String>, bytes: ByteArray, encoding: String? = null): MutableList<String> {
            val text = if (encoding == null || encoding.equals("UTF-8", true)) bytes.decodeToString()
                else CharsetICU.forNameICU(encoding).decode(bytes)
            if (text.isEmpty()) return result
            val lines = text.splitToSequence("\r\n", "\n", "\r").iterator()
            while (lines.hasNext()) {
                val line = lines.next()
                if (line.isNotEmpty() || lines.hasNext()) result.add(line)
            }
            return result
        }
    }
}
