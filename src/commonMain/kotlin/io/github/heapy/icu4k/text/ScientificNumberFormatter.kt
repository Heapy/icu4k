// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2014-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.StaticUnicodeSets
import io.github.heapy.icu4k.impl.createAvailabilityLock
import io.github.heapy.icu4k.lang.UCharacter
import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmStatic

/** Renders the exponent of an ICU scientific number as superscript or with user-supplied markup. */
class ScientificNumberFormatter private constructor(
    private val format: DecimalFormat,
    private val markup: Markup?,
) {
    private class Markup(val begin: String?, val end: String?)
    private val lock = createAvailabilityLock()
    private val preExponent = format.getDecimalFormatSymbols().let { symbols ->
        val digits = symbols.getDigits()
        buildString { append(symbols.getExponentMultiplicationSign()).append(digits[1]).append(digits[0]) }
    }

    fun format(number: Any?): String = numberFormatCurrencyLocked(format, lock) {
        val it = format.formatToCharacterIterator(number)
        val result = StringBuilder()
        it.first()
        while (it.current() != FORMAT_CHARACTER_DONE) {
            when {
                it.getAttribute(NumberFormatField.EXPONENT_SYMBOL) != null -> {
                    result.append(preExponent)
                    if (markup != null) result.append(markup.begin)
                    it.setIndex(it.getRunLimit(NumberFormatField.EXPONENT_SYMBOL))
                }
                markup == null && it.getAttribute(NumberFormatField.EXPONENT_SIGN) != null -> {
                    val limit = it.getRunLimit(NumberFormatField.EXPONENT_SIGN)
                    val cp = it.readCodePoint()
                    result.append(when {
                        StaticUnicodeSets.get(StaticUnicodeSets.Key.MINUS_SIGN).contains(cp) -> '⁻'
                        StaticUnicodeSets.get(StaticUnicodeSets.Key.PLUS_SIGN).contains(cp) -> '⁺'
                        else -> throw IllegalArgumentException()
                    })
                    it.setIndex(limit)
                }
                it.getAttribute(NumberFormatField.EXPONENT) != null -> {
                    val limit = it.getRunLimit(NumberFormatField.EXPONENT)
                    while (it.getIndex() < limit) {
                        if (markup == null) {
                            val digit = UCharacter.digit(it.readCodePoint())
                            if (digit < 0) throw IllegalArgumentException()
                            result.append(SUPERSCRIPT[digit])
                        } else {
                            result.append(it.current())
                            it.next()
                        }
                    }
                    if (markup != null) result.append(markup.end)
                }
                else -> {
                    result.append(it.current())
                    it.next()
                }
            }
        }
        // CharacterIterator uses U+FFFF as its sentinel even inside a literal affix.
        while (it.getIndex() < it.getEndIndex()) {
            result.append(it.current())
            it.next()
        }
        result.toString()
    }

    private fun FormatAttributedCharacterIterator.readCodePoint(): Int {
        val first = current()
        val second = next()
        if (!first.isHighSurrogate() || !second.isLowSurrogate()) return first.code
        next()
        return 0x10000 + ((first.code - 0xd800) shl 10) + second.code - 0xdc00
    }

    companion object {
        private const val SUPERSCRIPT = "⁰¹²³⁴⁵⁶⁷⁸⁹"

        @JvmStatic
        fun getSuperscriptInstance(locale: ULocale): ScientificNumberFormatter =
            ScientificNumberFormatter(NumberFormat.getScientificInstance(locale) as DecimalFormat, null)

        @JvmStatic
        fun getSuperscriptInstance(df: DecimalFormat): ScientificNumberFormatter =
            ScientificNumberFormatter(df.clone(), null)

        @JvmStatic
        fun getMarkupInstance(locale: ULocale, beginMarkup: String?, endMarkup: String?): ScientificNumberFormatter =
            ScientificNumberFormatter(NumberFormat.getScientificInstance(locale) as DecimalFormat, Markup(beginMarkup, endMarkup))

        @JvmStatic
        fun getMarkupInstance(df: DecimalFormat, beginMarkup: String?, endMarkup: String?): ScientificNumberFormatter =
            ScientificNumberFormatter(df.clone(), Markup(beginMarkup, endMarkup))
    }
}
