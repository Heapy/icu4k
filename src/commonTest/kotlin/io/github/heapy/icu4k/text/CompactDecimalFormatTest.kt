// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotSame

class CompactDecimalFormatTest {
    @Test
    fun shortAndLongRoundAtTheMagnitudeBoundary() {
        val en = ULocale("en")
        val short = CompactDecimalFormat.getInstance(en, CompactDecimalFormat.CompactStyle.SHORT)
        val long = CompactDecimalFormat.getInstance(en, CompactDecimalFormat.CompactStyle.LONG)
        assertEquals("1.2K", short.format(1234L))
        assertEquals("1M", short.format(999999L))
        assertEquals("-1.2 million", long.format(-1234567L))
        assertEquals(2, short.getMinimumGroupingDigits())
        val copy = assertIs<CompactDecimalFormat>(short.clone())
        assertNotSame(short, copy)
        copy.setMaximumSignificantDigits(3)
        assertEquals("1.23K", copy.format(1234L))
        assertEquals("1.2K", short.format(1234L))
    }

    @Test
    fun parsingIsDisabledEvenAfterCloning() {
        val f = CompactDecimalFormat.getInstance(ULocale("fr"), CompactStyle.LONG)
        val p = ParsePosition(1)
        assertFailsWith<UnsupportedOperationException> { f.parse("1 million", p) }
        assertFailsWith<UnsupportedOperationException> { f.clone().parseCurrency("1 million", p) }
        assertFailsWith<UnsupportedOperationException> { f.parse("1") }
        assertEquals(1, p.index)
    }
}
