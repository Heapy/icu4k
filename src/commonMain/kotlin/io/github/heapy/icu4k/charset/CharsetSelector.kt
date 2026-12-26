// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.impl.IntTrie
import io.github.heapy.icu4k.impl.PropsVectors
import io.github.heapy.icu4k.text.UTF16
import io.github.heapy.icu4k.text.UnicodeSet

/**
 * Select encodings that support every non-excluded code point in the input.
 * The constructor takes a snapshot of the requested names and exclusions.
 * An empty list selects the ICU provider's available names.
 */
class CharsetSelector(
    charsetList: List<String>,
    excludedCodePoints: UnicodeSet = UnicodeSet(),
    mappingTypes: Int = CharsetICU.ROUNDTRIP_SET,
) {
    private val encodings: Array<String>
    private val columns: Int
    private val trie: IntTrie
    private val vectors: IntArray

    init {
        @Suppress("DEPRECATION")
        require(mappingTypes == CharsetICU.ROUNDTRIP_SET || mappingTypes == CharsetICU.ROUNDTRIP_AND_FALLBACK_SET) {
            "Unsupported mappingTypes"
        }
        encodings = if (charsetList.isEmpty()) CharsetProviderICU.getAvailableNames() else charsetList.toTypedArray()
        columns = (encodings.size + 31) ushr 5
        val rows = PropsVectors(columns)
        for (i in 0 until columns) {
            rows.setValue(PropsVectors.ERROR_VALUE_CP, PropsVectors.ERROR_VALUE_CP, i, -1, -1)
        }
        val points = UnicodeSet()
        encodings.forEachIndexed { index, name ->
            CharsetICU.forNameICU(name).getUnicodeSet(points, mappingTypes)
            for (i in 0 until points.getRangeCount()) {
                rows.setValue(points.getRangeStart(i), points.getRangeEnd(i), index ushr 5, -1, 1 shl (index and 31))
            }
        }
        for (i in 0 until excludedCodePoints.getRangeCount()) {
            val start = excludedCodePoints.getRangeStart(i)
            val end = excludedCodePoints.getRangeEnd(i)
            for (j in 0 until columns) rows.setValue(start, end, j, -1, -1)
        }
        trie = rows.compactToTrieWithRowIndexes()
        vectors = rows.getCompactedArray()
    }

    /** Preserve caller order, aliases and duplicate entries in the result. */
    fun selectForString(unicodeText: CharSequence): List<String> {
        val mask = IntArray(columns) { -1 }
        var offset = 0
        while (offset < unicodeText.length) {
            val cp = UTF16.charAt(unicodeText, offset)
            val row = trie.getCodePointValue(cp)
            var remaining = 0
            for (col in mask.indices) {
                mask[col] = mask[col] and vectors[row + col]
                remaining = remaining or mask[col]
            }
            if (remaining == 0) return emptyList()
            offset += UTF16.getCharCount(cp)
        }
        return encodings.filterIndexed { i, _ -> mask[i ushr 5] and (1 shl (i and 31)) != 0 }
    }
}
