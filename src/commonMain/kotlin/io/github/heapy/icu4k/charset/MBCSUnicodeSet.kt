// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2006-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UTF16
import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.util.BinaryBuffer

/** The subsets of the base converter used by DBCS-only, ISO-2022 and HZ. */
internal enum class MBCSFilter { NONE, DBCS_ONLY, CNS_PLANES_1_2, SJIS, GR94, HZ }

internal fun MBCSConverterData.addUnicodeSet(target: UnicodeSet, fallback: Boolean = false) {
    val table = sharedData.mbcs
    if (options and 0x8000 != 0) {
        target.add(0, 0xd7ff).add(0xe000, 0x10ffff)
    } else {
        val filter = if (table.outputType.toInt() == 0xdb) MBCSFilter.DBCS_ONLY else MBCSFilter.NONE
        table.addFilteredUnicodeSet(target, fallback, filter)
    }
}

internal fun UConverterMBCSTable.addFilteredUnicodeSet(
    target: UnicodeSet,
    fallback: Boolean,
    filter: MBCSFilter,
) {
    val length = if (hasSupplementary()) 0x440 else 0x40
    val type = outputType.toInt()
    val width = when (type) {
        2, 9 -> 3
        3 -> 4
        else -> 2
    }
    val singleThreshold = if (fallback) 0x800 else 0xf00
    for (page in 0 until length) {
        val stage2 = fromUnicodeTable[page].code
        if (stage2 <= (if (type == 0) length else length / 2)) continue
        for (block in 0 until 64) {
            val first = (page shl 10) + (block shl 4)
            if (type == 0) {
                val index = fromUnicodeTable[stage2 + block].code
                if (index == 0) continue
                val values = fromUnicodeChars!!
                for (i in 0 until 16) {
                    if (values[(index + i) and 0xffff].code >= singleThreshold) target.add(first + i)
                }
                continue
            }
            val entry = fromUnicodeTableInts!![stage2 + block]
            if (entry == 0) continue
            var pos = width * 16 * (entry and 0xffff)
            for (i in 0 until 16) {
                val roundtrip = entry and (1 shl (16 + i)) != 0
                val included = when (filter) {
                    MBCSFilter.NONE -> when {
                        roundtrip -> true
                        !fallback -> false
                        else -> {
                            // ICU4J advances this cursor only when testing a fallback.
                            val nonzero = when (width) {
                                4 -> fromUnicodeInts!![pos / 4] != 0
                                3 -> fromUnicodeBytes!!.let { b ->
                                    b[pos].toInt() != 0 || b[pos + 1].toInt() != 0 || b[pos + 2].toInt() != 0
                                }
                                else -> fromUnicodeChars!![pos / 2].code != 0
                            }
                            pos += width
                            nonzero
                        }
                    }
                    MBCSFilter.CNS_PLANES_1_2 -> {
                        val take = (roundtrip || fallback) && (fromUnicodeBytes!![pos].toInt() and 255) in 0x81..0x82
                        pos += 3
                        take
                    }
                    else -> {
                        val take = (roundtrip || fallback) && filter.acceptsPair(fromUnicodeChars!![pos / 2].code)
                        pos += 2
                        take
                    }
                }
                if (included) target.add(first + i)
            }
        }
    }
    extIndexes?.let { extension ->
        val minimum = when {
            filter == MBCSFilter.CNS_PLANES_1_2 -> 3
            type == 0xdb || filter != MBCSFilter.NONE -> 2
            else -> 1
        }
        ExtensionSet(extension, target, fallback, minimum).addMappings(filter)
    }
}

private fun MBCSFilter.acceptsPair(value: Int, extension: Boolean = false): Boolean = when (this) {
    MBCSFilter.DBCS_ONLY -> value >= 0x100
    MBCSFilter.SJIS -> value in 0x8140..0xeffc
    MBCSFilter.GR94, MBCSFilter.HZ -> {
        // The extension test has no unsigned mask on the subtraction of 0xa1a1.
        val upper = if (this == MBCSFilter.HZ) 0xfdfe else 0xfefe
        (extension || value >= 0xa1a1) && value <= upper && (value and 255) in 0xa1..0xfe
    }
    else -> true
}

private class ExtensionSet(
    private val data: BinaryBuffer,
    private val target: UnicodeSet,
    private val fallback: Boolean,
    private val minimum: Int,
) {
    private val prefix = CharArray(19)
    private fun word(pos: Int) = MBCSFromUnicodeExtension.word(data, pos)
    private fun unit(pos: Int) = MBCSFromUnicodeExtension.unit(data, pos)
    private fun length(value: Int) = (value ushr 24) and 31
    private fun eligible(value: Int) = (value < 0 || fallback) && length(value) >= minimum
    private fun terminal(value: Int) = value and 0x60000000 == 0 && eligible(value)

    fun addMappings(filter: MBCSFilter) {
        val stage12 = word(40)
        val stage3 = word(52)
        val stage3b = word(60)
        val pages = word(data.position + 44)
        for (page in 0 until pages) {
            val start = unit(stage12 + 2 * page)
            if (start <= pages) continue
            for (block in 0 until 64) {
                val index = unit(stage12 + 2 * (start + block)) shl 2
                if (index == 0) continue
                for (i in 0 until 16) {
                    val value = word(stage3b + 4 * unit(stage3 + 2 * (index + i)))
                    if (value == 0) continue
                    val cp = (page shl 10) + (block shl 4) + i
                    if (value ushr 24 == 0) {
                        addStrings(value, UTF16.append(prefix, 0, cp), cp)
                    } else if (terminal(value)) {
                        val bytes = value and 0xffffff
                        val take = when (filter) {
                            MBCSFilter.CNS_PLANES_1_2 -> length(value) == 3 && bytes <= 0x82ffff
                            MBCSFilter.SJIS, MBCSFilter.GR94, MBCSFilter.HZ ->
                                length(value) == 2 && filter.acceptsPair(bytes, extension = true)
                            else -> true
                        }
                        if (take) target.add(cp)
                    }
                }
            }
        }
    }

    private fun addStrings(section: Int, size: Int, first: Int = -1) {
        val units = word(20) + 2 * section
        val values = word(24) + 4 * section
        val count = unit(units)
        val default = word(values)
        if (eligible(default)) {
            if (first >= 0) target.add(first) else target.add(prefix.concatToString(0, size))
        }
        for (i in 1..count) {
            if (size >= prefix.size) throw IndexOutOfBoundsException()
            prefix[size] = unit(units + 2 * i).toChar()
            val value = word(values + 4 * i)
            when {
                value == 0 -> continue
                value ushr 24 == 0 -> addStrings(value, size + 1)
                terminal(value) -> target.add(prefix.concatToString(0, size + 1))
            }
        }
    }
}
