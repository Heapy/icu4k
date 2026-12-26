// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DateRuleTest {
    private fun day(month: Int, date: Int) = GregorianCalendar(2024, month, date).getTime()

    @Test
    fun weekdaysAreInclusiveInBothDirections() {
        val firstMonday = SimpleDateRule(Calendar.MAY, 1, Calendar.MONDAY, true)
        val lastMonday = SimpleDateRule(Calendar.MAY, 31, Calendar.MONDAY, false)
        val start = day(Calendar.JANUARY, 1)
        assertEquals(day(Calendar.MAY, 6), firstMonday.firstAfter(start))
        assertEquals(day(Calendar.MAY, 27), lastMonday.firstAfter(start))
        val monday = day(Calendar.MAY, 6)
        assertEquals(monday, firstMonday.firstAfter(monday))
        assertTrue(firstMonday.isOn(Date(monday.getTime() + 3_600_000)))
        assertFalse(firstMonday.isOn(day(Calendar.MAY, 5)))
    }

    @Test
    fun rangesAdvanceAndRespectEffectiveDates() {
        val ranges = RangeDateRule()
        val newYear = day(Calendar.JANUARY, 1)
        val may = day(Calendar.MAY, 1)
        val december = day(Calendar.DECEMBER, 1)
        assertFalse(ranges.isBetween(newYear, december))
        ranges.add(december, SimpleDateRule(Calendar.DECEMBER, 1))
        ranges.add(newYear, null)
        ranges.add(may, SimpleDateRule(Calendar.JANUARY, 1))
        assertFalse(ranges.isOn(newYear))
        assertEquals(december, ranges.firstAfter(newYear))
        assertNull(ranges.firstBetween(newYear, december))
        assertTrue(ranges.isBetween(newYear, Date(december.getTime() + 1)))
        ranges.add(december, null)
        assertNull(ranges.firstBetween(newYear, day(Calendar.DECEMBER, 31)))
        assertFalse(ranges.isOn(december))
    }

    @Test
    fun transitionAtOccurrenceBelongsToNewRule() {
        val r = RangeDateRule()
        val start = day(Calendar.JANUARY, 1)
        val end = day(Calendar.JULY, 1)
        r.add(SimpleDateRule(Calendar.JULY, 1))
        r.add(end, null)
        assertNull(r.firstAfter(start))
        assertFalse(r.isBetween(start, null))
        assertFalse(r.isOn(end))
    }
}
