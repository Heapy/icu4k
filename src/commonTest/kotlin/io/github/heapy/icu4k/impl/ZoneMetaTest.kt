// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.util.TimeZone
import kotlin.test.*

class ZoneMetaTest {
    @Test fun customTimeZoneCacheUsesOffsetsEvenWhenIdsAreEqual() {
        val zero = ZoneMeta.getCustomTimeZone("GMT+00:00")!!
        val positive = ZoneMeta.getCustomTimeZone("GMT+00:00:42")!!
        val negative = ZoneMeta.getCustomTimeZone("GMT-00:00:42")!!
        assertEquals("GMT", positive.getID())
        assertEquals(0, zero.getRawOffset())
        assertEquals(42000, positive.getRawOffset())
        assertEquals(-42000, negative.getRawOffset())
        assertSame(positive, ZoneMeta.getCustomTimeZone("GMT+000042"))
        assertTrue(positive.isFrozen())
        assertFalse(ZoneMeta.getCustomTimeZone(42000).isFrozen())
        assertEquals(-42000, TimeZone.getTimeZone("GMT-00:00:42", TimeZone.TIMEZONE_ICU).getRawOffset())
        assertEquals(42000, TimeZone.getTimeZone("GMT+00:00:42", TimeZone.TIMEZONE_ICU).getRawOffset())
    }

    @Test fun systemPrototypesAndShortIds() {
        val zone = ZoneMeta.getSystemTimeZone("US/Pacific")!!
        assertTrue(zone.isFrozen())
        assertSame(zone, ZoneMeta.getSystemTimeZone("US/Pacific"))
        assertEquals("America/Los_Angeles", ZoneMeta.getCanonicalCLDRID(zone))
        assertEquals("uslax", ZoneMeta.getShortID(zone))
        assertNull(ZoneMeta.getSystemTimeZone("Unknown/Nowhere"))
        assertNull(ZoneMeta.getCustomTimeZone("GMT+25:00"))
    }
}
