// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.impl.TimeZoneGenericNames.GenericNameType
import io.github.heapy.icu4k.impl.TimeZoneGenericNames.Pattern
import io.github.heapy.icu4k.util.TimeZone
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.*

class TimeZoneGenericNamesTest {
    @Test fun cachedValuesAndEditableCopies() {
        val frozen = TimeZoneGenericNames.getInstance(ULocale.US)
        assertSame(frozen, TimeZoneGenericNames.getInstance(ULocale("en_US@currency=EUR")))
        assertTrue(frozen.isFrozen())
        assertFailsWith<UnsupportedOperationException> { frozen.setFormatPattern(Pattern.REGION_FORMAT, "X{0}") }
        val copy = frozen.cloneAsThawed()
        assertFalse(copy.isFrozen())
        assertSame(copy, copy.setFormatPattern(Pattern.REGION_FORMAT, "X{0}"))
        assertEquals("XUnited Kingdom", copy.getGenericLocationName("Europe/London"))
        assertEquals("United Kingdom Time", frozen.getGenericLocationName("Europe/London"))
        val types = setOf(GenericNameType.LOCATION)
        val match = assertNotNull(copy.findBestMatch("#XUnited Kingdom", 1, types))
        assertEquals("Europe/London", match.tzID())
        assertEquals(15, match.matchLength())
        assertEquals(GenericNameType.LOCATION, match.nameType())
        val next = copy.freeze().cloneAsThawed()
        assertEquals("XUnited Kingdom", next.getGenericLocationName("Europe/London"))
        next.setFormatPattern(Pattern.REGION_FORMAT, "{0}!")
        assertEquals("United Kingdom!", next.getGenericLocationName("Europe/London"))
        assertNull(next.find("XUnited Kingdom", 0, types))
        assertEquals("XUnited Kingdom", copy.getGenericLocationName("Europe/London"))
    }

    @Test fun emptyPatternDoesNotIndexAnEmptyName() {
        val names = TimeZoneGenericNames(ULocale.US, null).setFormatPattern(Pattern.REGION_FORMAT, "")
        repeat(2) { assertNull(names.getGenericLocationName("Europe/London")) }
        assertNull(names.findBestMatch("x", 0, setOf(GenericNameType.LOCATION)))
    }

    @Test fun locationDisplayUsesOverridableLookup() {
        val names = object : TimeZoneGenericNames(ULocale.US, null) {
            override fun getGenericLocationName(canonicalTzID: String?): String = "user:$canonicalTzID"
        }
        assertEquals("user:America/Los_Angeles", names.getDisplayName(
            TimeZone.getTimeZone("US/Pacific"), GenericNameType.LOCATION, 0L))
    }

    @Test fun zoneDisplayAndPrefixMatch() {
        val names = TimeZoneGenericNames(ULocale.US, null)
        assertEquals("Pacific Time", names.getDisplayName(TimeZone.getTimeZone("America/Los_Angeles"),
            GenericNameType.LONG, 1_719_792_000_000L))
        val match = names.findBestMatch("!Pacific Time", 1, setOf(GenericNameType.LONG))
        assertEquals(12, match?.matchLength())
        assertTrue(GenericNameType.LOCATION.isFallbackTypeOf(GenericNameType.LONG))
    }
}
