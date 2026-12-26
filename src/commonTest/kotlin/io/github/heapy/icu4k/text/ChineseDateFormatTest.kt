// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.Calendar
import io.github.heapy.icu4k.util.ChineseCalendar
import io.github.heapy.icu4k.util.Date
import io.github.heapy.icu4k.util.TimeZone
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame

class ChineseDateFormatTest {
    @Test
    fun chineseYearAndLeapMonthFields() {
        val df = ChineseDateFormat("U-M-d", ULocale("zh"))
        df.setTimeZone(TimeZone.GMT_ZONE)
        assertIs<ChineseCalendar>(df.getCalendar())
        assertIs<ChineseDateFormatSymbols>(df.getDateFormatSymbols())
        val copy = assertIs<ChineseDateFormat>(df.clone())
        val newYear = Date(1707566400000L)
        assertEquals("甲辰-1-1", df.format(newYear))
        copy.applyPattern("MM-dd")
        assertEquals("01-01", copy.format(newYear))
        assertEquals("甲辰-1-1", df.format(newYear))
        assertSame(ChineseDateFormat.Field.IS_LEAP_MONTH, ChineseDateFormat.Field.ofCalendarField(Calendar.IS_LEAP_MONTH))
        assertSame(DateFormat.Field.YEAR, ChineseDateFormat.Field.ofCalendarField(Calendar.YEAR))
    }

    @Test
    fun symbolsTakeSnapshotOfWideLeapPattern() {
        val symbols = ChineseDateFormatSymbols(ULocale("zh"))
        assertEquals("", symbols.getLeapMonth(0))
        assertEquals("闰", symbols.getLeapMonth(1))
        val original = symbols.getLeapMonthPattern(DateFormatSymbols.FORMAT, DateFormatSymbols.WIDE)
        try {
            symbols.setLeapMonthPattern("new{0}", DateFormatSymbols.FORMAT, DateFormatSymbols.WIDE)
            assertEquals("闰", assertIs<ChineseDateFormatSymbols>(symbols.clone()).getLeapMonth(1))
        } finally {
            symbols.setLeapMonthPattern(original, DateFormatSymbols.FORMAT, DateFormatSymbols.WIDE)
        }
        assertFailsWith<IndexOutOfBoundsException> { symbols.getLeapMonth(2) }
    }
}
