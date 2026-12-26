// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import com.ibm.icu.util.EasterHoliday as JEaster
import com.ibm.icu.util.Holiday as JHoliday
import com.ibm.icu.util.ULocale as JLocale
import kotlin.test.Test
import kotlin.test.assertEquals

class HolidayOracleTest {
    @Test
    fun easterAcrossCalendarReformsAndOffsets() {
        for (orthodox in listOf(false, true)) for (offset in listOf(-48, -2, 0, 1, 39, 60)) {
            val a = JEaster(offset, orthodox, "test")
            val b = EasterHoliday(offset, orthodox, "test")
            for (year in listOf(1400, 1500, 1581, 1582, 1583, 1700, 1800, 1900, 1999, 2000, 2024, 2038, 2100, 2500)) {
                val start = GregorianCalendar(year, 0, 1).getTime()
                val event = a.firstAfter(start)
                val label = "$orthodox $offset $year"
                assertEquals(event, b.firstAfter(start), label)
                assertEquals(a.firstAfter(Date(event.time + 1)), b.firstAfter(Date(event.time + 1)), label)
                assertEquals(a.isOn(event), b.isOn(event), label)
                assertEquals(a.firstBetween(start, event), b.firstBetween(start, event), label)
            }
        }
    }

    @Test
    fun allRegionalTablesNamesAndContemporaryDates() {
        val regions = listOf(
            "", "da", "da_DK", "de", "de_AT", "de_DE", "el", "el_GR", "en", "en_CA", "en_GB", "en_US",
            "es", "es_MX", "fr", "fr_CA", "fr_FR", "it", "it_IT", "iw", "iw_IL", "ja_JP", "he_IL",
            "en_US_POSIX", "fr_BE", "en_AU", "zz_ZZ",
        )
        for (id in regions) {
            val upstream = JHoliday.getHolidays(JLocale(id))
            val local = Holiday.getHolidays(ULocale(id))
            assertEquals(upstream.size, local.size, id)
            for ((i, holiday) in upstream.withIndex()) {
                val current = local[i]
                for (display in regions) {
                    assertEquals(holiday.getDisplayName(JLocale(display)), current.getDisplayName(ULocale(display)), "$id $i $display")
                }
                for (year in listOf(1990, 2000, 2024, 2050)) {
                    val jan = GregorianCalendar(year, 0, 1).getTime()
                    val day = holiday.firstAfter(jan)
                    assertEquals(day, current.firstAfter(jan), "$id $i $year")
                    if (day != null) assertEquals(holiday.isOn(day), current.isOn(day))
                }
            }
        }
    }
}
