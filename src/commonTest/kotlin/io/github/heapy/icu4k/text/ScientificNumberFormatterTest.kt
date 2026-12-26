// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ScientificNumberFormatterTest {
    private val locale = ULocale("en_US")

    @Test
    fun formatsByFieldAndOwnsItsFormat() {
        val df = DecimalFormat("'E='0.00E+00' E'", DecimalFormatSymbols(locale))
        val superscript = ScientificNumberFormatter.getSuperscriptInstance(df)
        val markup = ScientificNumberFormatter.getMarkupInstance(df, "<sup>", "</sup>")
        df.applyPattern("0")
        assertEquals("E=1.23×10⁺⁰³ E", superscript.format(1230))
        assertEquals("E=1.23×10<sup>-03</sup> E", markup.format(0.00123))
        assertEquals("E=1.23×10⁻⁰³ E", superscript.format(0.00123))
        assertEquals("1230", ScientificNumberFormatter.getSuperscriptInstance(df).format(1230))
    }

    @Test
    fun handlesSpecialValuesAndCustomSeparators() {
        val fmt = ScientificNumberFormatter.getMarkupInstance(locale, "[", "]")
        assertEquals("1×10[3]", fmt.format(1000L))
        assertEquals("NaN", fmt.format(Double.NaN))
        assertEquals("-∞", fmt.format(Double.NEGATIVE_INFINITY))
        val symbols = DecimalFormatSymbols(locale)
        symbols.setExponentMultiplicationSign(" * ")
        symbols.setExponentSeparator("EXP")
        symbols.setMinusSignString("!")
        val df = DecimalFormat("0E0", symbols)
        assertEquals("1 * 10[!1]", ScientificNumberFormatter.getMarkupInstance(df, "[", "]").format(0.1))
        assertFailsWith<IllegalArgumentException> { ScientificNumberFormatter.getSuperscriptInstance(df).format(0.1) }
    }
}
