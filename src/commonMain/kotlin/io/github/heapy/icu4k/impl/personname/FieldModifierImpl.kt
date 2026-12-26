// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.personname

import io.github.heapy.icu4k.lang.UCharacter
import io.github.heapy.icu4k.text.BreakIterator
import io.github.heapy.icu4k.text.CaseMap
import io.github.heapy.icu4k.text.PersonName.FieldModifier
import io.github.heapy.icu4k.text.SimpleFormatter
import io.github.heapy.icu4k.util.ULocale

internal class FieldModifierImpl(private val locale: ULocale, initial: String, sequence: String) {
    private val initialFormat = SimpleFormatter.compile(initial)
    private val sequenceFormat = SimpleFormatter.compile(sequence)

    fun apply(modifier: FieldModifier, value: String, retain: Boolean): String? = when (modifier) {
        FieldModifier.PREFIX -> ""
        FieldModifier.ALL_CAPS -> UCharacter.toUpperCase(locale, value)
        FieldModifier.INITIAL_CAP -> title.apply(locale, null, value)
        FieldModifier.INITIAL -> initials(value, retain)
        FieldModifier.MONOGRAM -> firstCluster(value)
        else -> value
    }

    private fun initials(value: String, retain: Boolean): String? {
        val words = BreakIterator.getWordInstance(locale)
        words.setText(value)
        val separator = StringBuilder()
        var result: String? = null
        var start = words.first()
        while (true) {
            val end = words.next()
            if (end == BreakIterator.DONE) break
            val first = value[start]
            if (UCharacter.isLetter(first.code)) {
                val initial = initialFormat.format(firstCluster(value.substring(start, end)))
                result = when {
                    result == null -> initial
                    retain -> (result + separator + initial).also { separator.clear() }
                    else -> sequenceFormat.format(result, initial)
                }
            } else if (retain) {
                if (UCharacter.isWhitespace(first.code)) separator.append(first)
                else separator.append(value, start, end)
            }
            start = end
        }
        return result
    }

    private fun firstCluster(value: String): String {
        if (value.isEmpty()) return ""
        val it = BreakIterator.getCharacterInstance(ULocale.ROOT)
        it.setText(value)
        return value.substring(0, it.next())
    }

    private companion object {
        val title = CaseMap.toTitle().wholeString().noLowercase()
    }
}
