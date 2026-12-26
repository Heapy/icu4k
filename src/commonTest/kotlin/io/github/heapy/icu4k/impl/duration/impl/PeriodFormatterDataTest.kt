// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

import io.github.heapy.icu4k.impl.duration.TimeUnit
import io.github.heapy.icu4k.util.MissingResourceException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class PeriodFormatterDataTest {
    private val service = ResourceBasedPeriodFormatterDataService.getInstance()

    @Test
    fun parentFallbackKeywordsAndPluralForms() {
        val ru = service.get("ru_RU@calendar=gregorian")
        assertSame(ru, service.get("ru_RU"))
        fun years(count: Int) = buildString {
            ru.appendUnit(TimeUnit.YEAR, count * 1000, 0, 0, true, false, false, true, false, this)
        }
        assertEquals("1 год", years(1))
        assertEquals("2 года", years(2))
        assertEquals("11 лет", years(11))
        assertEquals("21 год", years(21))
        assertEquals(15, service.getAvailableLocales().size)
        assertFailsWith<MissingResourceException> { service.get("zz_XX") }
    }

    @Test
    fun decimalAndEastAsianDigits() {
        val en = service.get("en")
        assertEquals("007.03", buildString { en.appendCountValue(7038, 3, 2, this) })
        assertEquals("456", buildString { en.appendDigits(123456, 1, 3, this) })
        assertEquals("十二", Utils.chineseNumber(12, Utils.ChineseDigits.SIMPLIFIED))
        assertEquals("兩百零二", Utils.chineseNumber(202, Utils.ChineseDigits.TRADITIONAL))
        assertEquals("십이", Utils.chineseNumber(12, Utils.ChineseDigits.KOREAN))
    }
}
