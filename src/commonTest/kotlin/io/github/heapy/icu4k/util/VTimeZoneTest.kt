// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class VTimeZoneTest {
    private val source = """
        BEGIN:VTIMEZONE
        TZID:Example/Zone
        TZURL:https://example.test/
         long
        LAST-MODIFIED:19700101T000000Z
        X-EXTRA:preserve
        BEGIN:DAYLIGHT
        DTSTART:20240310T020000
        TZOFFSETFROM:-0500
        TZOFFSETTO:-0400
        RRULE:FREQ=YEARLY;BYMONTH=3;BYDAY=2SU
        END:DAYLIGHT
        BEGIN:STANDARD
        DTSTART:20241103T020000
        TZOFFSETFROM:-0400
        TZOFFSETTO:-0500
        RRULE:FREQ=YEARLY;BYMONTH=11;BYDAY=1SU
        END:STANDARD
        END:VTIMEZONE
    """.trimIndent()

    @Test
    fun unfoldedPropertiesAndLocalTransitionTimes() {
        val zone = assertNotNull(VTimeZone.parse("BEGIN:VCALENDAR\n$source\nEND:VCALENDAR"))
        assertEquals("Example/Zone", zone.getID())
        assertEquals("https://example.test/long", zone.getTZURL())
        assertEquals(0L, zone.getLastModified()!!.getTime())
        val spring = 1710054000000L
        assertEquals(-18000000, zone.getOffset(spring - 1))
        assertEquals(-14400000, zone.getOffset(spring))
        assertEquals(spring, zone.getNextTransition(spring, true)!!.getTime())
        assertEquals(1730613600000L, zone.getNextTransition(spring, false)!!.getTime())
        zone.setTZURL(null)
        zone.setLastModified(Date(951782400010L))
        val saved = buildString { zone.write(this) }
        assertTrue("X-EXTRA:preserve\r\n" in saved)
        assertTrue("LAST-MODIFIED:20000229T000000Z\r\n" in saved)
        assertTrue("TZURL" !in saved)
        assertTrue(zone.hasEquivalentTransitions(VTimeZone.parse(saved), 0L, 4102444800000L))
    }

    @Test
    fun roundTripFixedAndHistoricalZones() {
        for (id in listOf("GMT+05:45", "Australia/Lord_Howe", "Pacific/Apia", "Asia/Kathmandu", "Europe/Warsaw")) {
            val zone = assertNotNull(VTimeZone.create(id))
            val text = buildString { zone.write(this) }
            val copy = assertNotNull(VTimeZone.parse(text), id)
            val limit = 2208988800000L
            var time = 0L
            while (time < limit) {
                assertEquals(zone.getOffset(time), copy.getOffset(time), "$id $time")
                val next = zone.getNextTransition(time, false)?.getTime() ?: break
                assertTrue(next > time)
                assertEquals(zone.getOffset(next - 1), copy.getOffset(next - 1), "$id before $next")
                time = next
            }
            assertEquals(text, buildString { copy.write(this) })
        }
    }

    @Test
    fun explicitDatesAndSplitMonthWindows() {
        val rule = "RRULE:FREQ=YEARLY;BYMONTH=3;BYDAY=2SU"
        val dates = "RDATE:20240310T070000Z,20250309T020000"
        val explicit = assertNotNull(VTimeZone.parse(source.replace(rule, dates)))
        val timeRule = explicit.getTimeZoneRules().filterIsInstance<TimeArrayTimeZoneRule>().single()
        assertEquals(listOf(1710054000000L, 1741503600000L), timeRule.getStartTimes().toList())
        val split = "RRULE:FREQ=YEARLY;BYMONTH=3;BYDAY=SU;BYMONTHDAY=1,2,3,4\n" +
            "RRULE:FREQ=YEARLY;BYMONTH=2;BYDAY=SU;BYMONTHDAY=-3,-2,-1"
        val window = assertNotNull(VTimeZone.parse(source.replace(rule, split)))
        val annual = window.getTimeZoneRules().filterIsInstance<AnnualTimeZoneRule>().single { it.getDSTSavings() != 0 }
        assertEquals(1, annual.getRule()!!.getRuleMonth())
        assertEquals(26, annual.getRule()!!.getRuleDayOfMonth())
    }

    @Test
    fun invalidComponentsAndFrozenClones() {
        assertNull(VTimeZone.create("Invalid/Zone"))
        for (invalid in listOf(
            source.substringBefore("END:VTIMEZONE"), source.replace("TZID:", "X-ID:"),
            source.replace("FREQ=YEARLY", "FREQ=WEEKLY"), source.replace("20240310", "20240230"),
            source.replace("BYDAY=2SU", "BYDAY=5SU"), source.replace("-0400", "0400"),
            source.replace("BEGIN:DAYLIGHT", "BEGIN:UNKNOWN"), source.replace("RRULE:", "RDATE:20240310T020000\nRRULE:"),
        )) assertNull(VTimeZone.parse(invalid), invalid)
        val zone = assertNotNull(VTimeZone.parse(source)).freeze()
        assertSame(zone, zone.clone())
        assertFailsWith<UnsupportedOperationException> { zone.setRawOffset(0) }
        assertFailsWith<UnsupportedOperationException> { zone.setTZURL(null) }
        assertFailsWith<UnsupportedOperationException> { zone.setLastModified(null) }
        val clone = zone.cloneAsThawed()
        clone.setID("custom")
        clone.setTZURL(null)
        assertEquals("Example/Zone", zone.getID())
        assertNotNull(zone.getTZURL())
        assertTrue(zone.hasSameRules(clone))
    }
}
