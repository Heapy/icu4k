// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2008-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.ICUBinary
import io.github.heapy.icu4k.util.ParseException

/** Sorted CFU v2 keys carry a 24-bit code point and the UTF-16 replacement length minus one. */
internal class ConfusableData private constructor(
    private val keys: IntArray,
    private val values: ShortArray,
    private val strings: String,
) {
    fun append(cp: Int, dest: StringBuilder) {
        var low = 0
        var high = keys.size
        while (low < high) {
            val mid = (low + high) ushr 1
            val key = keys[mid]
            val current = key and 0xffffff
            when {
                current < cp -> low = mid + 1
                current > cp -> high = mid
                else -> {
                    val length = (key ushr 24) + 1
                    val value = values[mid].toInt() and 0xffff
                    if (length == 1) dest.append(value.toChar())
                    else dest.appendRange(strings, value, value + length)
                    return
                }
            }
        }
        UTF16.append(dest, cp)
    }

    override fun equals(other: Any?): Boolean = this === other || other is ConfusableData &&
        keys.contentEquals(other.keys) && values.contentEquals(other.values) && strings == other.strings

    override fun hashCode(): Int = keys.contentHashCode() xor values.contentHashCode() xor strings.hashCode()

    companion object {
        val default by lazy {
            val bytes = ICUBinary.getRequiredData("confusables.cfu")
            ICUBinary.readHeader(bytes, 0x43667520) { it[0].toInt() == 2 }
            val base = bytes.position
            require(bytes.readInt() == 0x3845fdef) { "Bad Spoof Check Data." }
            bytes.skip(8)
            val keyOffset = bytes.readInt()
            val keyCount = bytes.readInt()
            val valueOffset = bytes.readInt()
            val valueCount = bytes.readInt()
            val stringOffset = bytes.readInt()
            val stringSize = bytes.readInt()
            require(keyCount == valueCount)
            bytes.position = base + keyOffset
            val keys = ICUBinary.getInts(bytes, keyCount, 0)
            bytes.position = base + valueOffset
            val values = ICUBinary.getShorts(bytes, valueCount, 0)
            bytes.position = base + stringOffset
            ConfusableData(keys, values, ICUBinary.getString(bytes, stringSize, 0))
        }

        private val record = Regex(
            """[ \t]*([0-9A-Fa-f]+)[ \t]+;[ \t]*([0-9A-Fa-f]+(?:[ \t]+[0-9A-Fa-f]+)*)[ \t]*;\s*(?:SL|SA|ML|MA)[ \t]*(?:#.*)?"""
        )
        private val hex = Regex("[0-9A-Fa-f]+")

        /** Compile a Unicode confusables.txt stream, preserving source line and UTF-16 offsets. */
        fun parse(lines: Sequence<String>): ConfusableData {
            val table = mutableMapOf<Int, String>()
            val pool = mutableSetOf<String>()
            var offset = 0
            for ((i, original) in lines.withIndex()) {
                val line = if (i == 0 && original.startsWith('\ufeff')) " " + original.substring(1) else original
                val start = offset
                offset += line.length + 1
                val content = line.trimStart(' ', '\t')
                if (content.isEmpty() || content.startsWith('#')) continue
                val match = record.matchEntire(line)
                    ?: throw ParseException("Confusables, line ${i + 1}: Unrecognized Line: $line", start)
                fun code(value: String, field: Int): Int {
                    val cp = value.toIntOrNull(16)
                    if (cp == null || cp > 0x10ffff) {
                        val invalid = if (field == 1 || cp == null) value else cp.toString(16)
                        val column = if (field == 1) line.length - content.length
                            else line.indexOf(match.groupValues[2], line.indexOf(';') + 1)
                        throw ParseException("Confusables, line ${i + 1}: Bad code point: $invalid", start + column)
                    }
                    return cp
                }
                val key = code(match.groupValues[1], 1)
                val mapped = buildString {
                    for (token in hex.findAll(match.groupValues[2])) UTF16.append(this, code(token.value, 2))
                }
                require(mapped.length <= 256) { "Confusable prototypes cannot be longer than 256 entries." }
                table[key] = mapped
                pool.add(mapped)
            }
            val strings = StringBuilder()
            val indexes = mutableMapOf<String, Int>()
            for (s in pool.sortedWith(compareBy<String> { it.length }.thenBy { it })) {
                if (s.length == 1) continue
                require(strings.length <= 0xffff) { "Confusable prototype table is too large." }
                indexes[s] = strings.length
                strings.append(s)
            }
            val keys = table.keys.toIntArray().apply { sort() }
            val values = ShortArray(keys.size)
            for (idx in keys.indices) {
                val s = table.getValue(keys[idx])
                keys[idx] = keys[idx] or ((s.length - 1) shl 24)
                values[idx] = (if (s.length == 1) s[0].code else indexes.getValue(s)).toShort()
            }
            return ConfusableData(keys, values, strings.toString())
        }
    }
}
