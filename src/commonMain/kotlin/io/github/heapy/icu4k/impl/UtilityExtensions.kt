// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2002-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.text.Replaceable
import io.github.heapy.icu4k.text.ReplaceableString
import io.github.heapy.icu4k.text.Transliterator.Position
import io.github.heapy.icu4k.text.UnicodeMatcher

object UtilityExtensions {
    fun appendToRule(rule: StringBuilder, text: String, isLiteral: Boolean, escapeUnprintable: Boolean, quoteBuf: StringBuilder) =
        Utility.appendToRule(rule, text, isLiteral, escapeUnprintable, quoteBuf)

    fun appendToRule(rule: StringBuilder, matcher: UnicodeMatcher?, escapeUnprintable: Boolean, quoteBuf: StringBuilder) =
        Utility.appendToRule(rule, matcher, escapeUnprintable, quoteBuf)

    fun formatInput(input: Replaceable, pos: Position): String = formatInput(input as ReplaceableString, pos)
    fun formatInput(appendTo: StringBuilder, input: Replaceable, pos: Position): StringBuilder =
        formatInput(appendTo, input as ReplaceableString, pos)

    fun formatInput(input: ReplaceableString, pos: Position): String =
        Utility.escape(formatInput(StringBuilder(), input, pos).toString())

    fun formatInput(appendTo: StringBuilder, input: ReplaceableString, pos: Position): StringBuilder = with(pos) {
        if (contextStart >= 0 && contextStart <= start && start <= limit && limit <= contextLimit && contextLimit <= input.length()) {
            appendTo.append('{').append(input.substring(contextStart, start))
                .append('|').append(input.substring(start, limit))
                .append('|').append(input.substring(limit, contextLimit)).append('}')
        } else {
            appendTo.append("INVALID Position {cs=$contextStart, s=$start, l=$limit, cl=$contextLimit} on $input")
        }
    }
}
