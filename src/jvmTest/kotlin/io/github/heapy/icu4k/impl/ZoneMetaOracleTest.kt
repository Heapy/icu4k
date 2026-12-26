// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.ZoneMeta as JavaMeta
import com.ibm.icu.util.TimeZone as JavaTimeZone
import io.github.heapy.icu4k.util.TimeZone
import kotlin.test.*

class ZoneMetaOracleTest {
    @Test fun allSystemZonePrototypes() {
        for (type in JavaTimeZone.SystemTimeZoneType.values()) {
            assertEquals(JavaMeta.getAvailableIDs(type, null, null),
                ZoneMeta.getAvailableIDs(TimeZone.SystemTimeZoneType.valueOf(type.name), null, null))
        }
        for (id in JavaTimeZone.getAvailableIDs()) {
            val expected = JavaMeta.getSystemTimeZone(id)
            val actual = ZoneMeta.getSystemTimeZone(id)
            assertEquals(expected?.id, actual?.getID(), id)
            if (expected == null || actual == null) continue
            assertEquals(JavaMeta.getCanonicalCLDRID(expected), ZoneMeta.getCanonicalCLDRID(actual), id)
            assertEquals(JavaMeta.getShortID(expected), ZoneMeta.getShortID(actual), id)
            assertEquals(expected.isFrozen, actual.isFrozen(), id)
            assertEquals(expected.rawOffset, actual.getRawOffset(), id)
        }
    }

    @Test fun normalizedGmtAndMutableOffsets() {
        for (second in listOf(0, 1, 15, 59)) for (sign in listOf("-", "+")) {
            val id = "GMT${sign}00:00:${second.toString().padStart(2, '0')}"
            val expected = JavaMeta.getCustomTimeZone(id)
            val actual = ZoneMeta.getCustomTimeZone(id)!!
            assertEquals(expected.id, actual.getID(), id)
            assertEquals(expected.rawOffset, actual.getRawOffset(), id)
            assertEquals(expected.rawOffset, TimeZone.getTimeZone(id, TimeZone.TIMEZONE_ICU).getRawOffset(), id)
        }
        for (offset in listOf(0, 1, -999, 3001, -9876543, 86400000, Int.MIN_VALUE, Int.MAX_VALUE)) {
            val expected = JavaMeta.getCustomTimeZone(offset)
            val actual = ZoneMeta.getCustomTimeZone(offset)
            assertEquals(expected.id, actual.getID())
            assertEquals(expected.rawOffset, actual.getRawOffset())
            assertEquals(expected.isFrozen, actual.isFrozen())
        }
    }
}
