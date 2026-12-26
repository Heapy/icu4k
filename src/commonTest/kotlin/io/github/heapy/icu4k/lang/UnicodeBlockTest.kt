// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.lang

import io.github.heapy.icu4k.lang.UCharacter.UnicodeBlock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class UnicodeBlockTest {
    @Suppress("DEPRECATION")
    @Test
    fun canonicalIdsNamesAndHistoricalAliases() {
        assertSame(UnicodeBlock.BASIC_LATIN, UnicodeBlock.of('x'.code))
        assertSame(UnicodeBlock.EMOTICONS, UnicodeBlock.of(0x1f600))
        assertSame(UnicodeBlock.INVALID_CODE, UnicodeBlock.of(0x110000))
        assertSame(UnicodeBlock.INVALID_CODE, UnicodeBlock.getInstance(-1))
        assertSame(UnicodeBlock.NO_BLOCK, UnicodeBlock.getInstance(0))
        assertSame(UnicodeBlock.PRIVATE_USE, UnicodeBlock.PRIVATE_USE_AREA)
        assertSame(UnicodeBlock.CYRILLIC_SUPPLEMENT, UnicodeBlock.getInstance(97))
        assertNotSame(UnicodeBlock.CYRILLIC_SUPPLEMENTARY, UnicodeBlock.CYRILLIC_SUPPLEMENT)
        assertSame(UnicodeBlock.BASIC_LATIN, UnicodeBlock.forName(" basic_- LATin"))
        assertFailsWith<IllegalArgumentException> { UnicodeBlock.forName("not a block") }
        val count = UCharacter.getIntPropertyMaxValue(UProperty.BLOCK) + 1
        assertEquals(347, count)
        for (i in 0 until count) {
            val name = UCharacter.getPropertyValueName(UProperty.BLOCK, i, UProperty.NameChoice.LONG)!!
            val entry = UnicodeBlock.getInstance(i)
            assertEquals(i, entry.getID())
            assertSame(entry, UnicodeBlock.forName(name))
        }
    }

    @Test
    fun samplePropertyValues() {
        assertEquals(UCharacter.EastAsianWidth.WIDE, UCharacter.getIntPropertyValue('水'.code, UProperty.EAST_ASIAN_WIDTH))
        assertEquals(UCharacter.WordBreak.ALETTER, UCharacter.getIntPropertyValue('a'.code, UProperty.WORD_BREAK))
        assertEquals(UCharacter.LineBreak.LINE_FEED, UCharacter.getIntPropertyValue(10, UProperty.LINE_BREAK))
        assertEquals(UCharacter.IndicConjunctBreak.LINKER.ordinal, UCharacter.getIntPropertyValue(0x094d, UProperty.INDIC_CONJUNCT_BREAK))
    }
}
