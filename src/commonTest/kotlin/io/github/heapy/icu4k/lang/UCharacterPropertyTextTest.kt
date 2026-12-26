// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class UCharacterPropertyTextTest {
    @Test
    fun propertiesUseNamesSimpleCaseMappingsAndStableDecimals() {
        fun text(prop: Int, ch: Char): String? =
            UCharacter.getStringPropertyValue(prop, ch.code, UProperty.NameChoice.LONG)
        assertEquals("Uppercase_Letter", text(UProperty.GENERAL_CATEGORY, 'A'))
        assertEquals("Latin", text(UProperty.SCRIPT, 'a'))
        assertEquals("LATIN CAPITAL LETTER A", text(UProperty.NAME, 'A'))
        assertEquals("0.5", text(UProperty.NUMERIC_VALUE, '½'))
        assertEquals("-1.23456789E8", text(UProperty.NUMERIC_VALUE, 'A'))
        assertEquals("1.1.0.0", text(UProperty.AGE, 'a'))
        assertEquals(")", text(UProperty.BIDI_MIRRORING_GLYPH, '('))
        assertEquals("ß", text(UProperty.UPPERCASE_MAPPING, 'ß'))
        assertEquals("σ", text(UProperty.CASE_FOLDING, 'ς'))
        assertNull(text(UProperty.NAME, '\u0000'))
        assertFailsWith<IllegalArgumentException> { text(-1, 'a') }
    }

    @Test
    fun legacyNumerals() {
        for ((digit, ch) in "〇一二三四五六七八九十".withIndex()) assertEquals(digit, UCharacter.getHanNumericValue(ch.code))
        assertEquals(1000, UCharacter.getHanNumericValue('仟'.code))
        assertEquals(100000000, UCharacter.getHanNumericValue('億'.code))
        assertEquals(-1, UCharacter.getHanNumericValue('1'.code))
    }
}
