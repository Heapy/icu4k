// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import com.ibm.icu.util.RangeDateRule as JRange
import com.ibm.icu.util.SimpleDateRule as JSimple
import kotlin.test.Test
import kotlin.test.assertEquals

class DateRuleOracleTest {
    @Test
    fun annualRecurrencesOverWeekdayOffsets() {
        for (month in listOf(0, 1, 4, 9, 11)) for (day in listOf(1, 15, 29)) for (weekday in -7..7) {
            val a = JSimple(month, day, kotlin.math.abs(weekday), weekday > 0)
            val b = SimpleDateRule(month, day, kotlin.math.abs(weekday), weekday > 0)
            for (year in listOf(1900, 1970, 2000, 2024, 2100)) {
                val start = GregorianCalendar(year, month, day).getTime()
                val expected = a.firstAfter(start)
                assertEquals(expected, b.firstAfter(start))
                assertEquals(a.isOn(start), b.isOn(start))
                assertEquals(a.isOn(expected), b.isOn(expected))
                for (offset in -1L..1L) {
                    val end = Date(expected.time + offset)
                    assertEquals(a.firstBetween(start, end), b.firstBetween(start, end))
                    assertEquals(a.isBetween(start, end), b.isBetween(start, end))
                }
            }
        }
    }

    @Test
    fun effectiveRangeWithExistingMatch() {
        val old = JRange()
        val current = RangeDateRule()
        for (year in listOf(1990, 2000, 2010)) {
            val date = GregorianCalendar(year, 0, 1).getTime()
            val m = (year - 1990) / 10
            old.add(date, JSimple(m, 7))
            current.add(date, SimpleDateRule(m, 7))
        }
        for (year in listOf(1990, 1994, 2004, 2009, 2010, 2024)) {
            val from = GregorianCalendar(year, 0, 1).getTime()
            val to = GregorianCalendar(year, 11, 31).getTime()
            assertEquals(old.firstAfter(from), current.firstAfter(from))
            assertEquals(old.firstBetween(from, to), current.firstBetween(from, to))
            val d = old.firstAfter(from)
            assertEquals(old.isOn(d), current.isOn(d))
        }
    }
}
