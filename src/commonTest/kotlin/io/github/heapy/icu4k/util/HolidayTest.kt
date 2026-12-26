// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class HolidayTest {
    private fun date(month: Int, day: Int) = GregorianCalendar(2024, month, day).getTime()

    @Test
    fun easterDatesAndRelativeFeasts() {
        val start = date(0, 1)
        assertEquals(date(2, 31), EasterHoliday.EASTER_SUNDAY.firstAfter(start))
        assertEquals(date(2, 29), EasterHoliday.GOOD_FRIDAY.firstAfter(start))
        assertEquals(date(4, 5), EasterHoliday(0, true, "Pascha").firstAfter(start))
        assertTrue(EasterHoliday.EASTER_MONDAY.isOn(date(3, 1)))
        assertFalse(EasterHoliday.EASTER_MONDAY.isBetween(start, date(3, 1)))
        assertEquals(date(9, 3), HebrewHoliday.ROSH_HASHANAH.firstAfter(start))
    }

    @Test
    fun regionalBundlesAndNameFallback() {
        val us = Holiday.getHolidays(ULocale("en_US"))
        val thanksgiving = us.first { it.getDisplayName(ULocale("en_US")) == "Thanksgiving" }
        assertEquals(date(10, 28), thanksgiving.firstAfter(date(0, 1)))
        assertEquals("Christtag", SimpleHoliday.CHRISTMAS.getDisplayName(ULocale("de_AT")))
        assertEquals("Weihnachtstag", SimpleHoliday.CHRISTMAS.getDisplayName(ULocale("de_DE")))
        assertEquals("Christmas", SimpleHoliday.CHRISTMAS.getDisplayName(ULocale.ROOT))
        assertTrue(Holiday.getHolidays(ULocale.ROOT).isEmpty())
        assertNotNull(UResourceBundle.getBundleInstance("com.ibm.icu.impl.data.HolidayBundle", ULocale("fr_FR")).getObject("holidays"))
    }

    @Test
    fun namedRulesAreReplaceable() {
        val day = SimpleHoliday(0, 2, "test")
        val replacement = SimpleDateRule(1, 3)
        day.setRule(replacement)
        assertSame(replacement, day.getRule())
        assertEquals(date(1, 3), day.firstAfter(date(0, 1)))
    }
}
