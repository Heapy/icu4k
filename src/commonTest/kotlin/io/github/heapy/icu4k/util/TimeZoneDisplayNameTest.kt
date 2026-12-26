// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TimeZoneDisplayNameTest {
    @Test fun localizedLayout() {
        assertEquals("right-to-left", ULocale("ar_EG").getCharacterOrientation())
        assertEquals("left-to-right", ULocale("es_MX").getCharacterOrientation())
        assertEquals("top-to-bottom", ULocale("ar_EG").getLineOrientation())
    }

    @Test fun specificGenericAndNumericNames() {
        val zone = TimeZone.getTimeZone("America/Los_Angeles")
        val en = ULocale("en_US")
        assertEquals("Pacific Time", zone.getDisplayName(en))
        assertEquals("Pacific Standard Time", zone.getDisplayName(false, TimeZone.LONG, en))
        assertEquals("PDT", zone.getDisplayName(true, TimeZone.SHORT, en))
        assertEquals("GMT-07:00", zone.getDisplayName(true, TimeZone.LONG_GMT, en))
        assertEquals("-0800", zone.getDisplayName(false, TimeZone.SHORT_GMT, en))
        assertEquals(zone.getDisplayName(ULocale.getDefault(ULocale.Category.DISPLAY)), zone.getDisplayName())
        assertEquals(zone.getDisplayName(true, 5, ULocale.getDefault(ULocale.Category.DISPLAY)), zone.getDisplayName(true, 5))
        assertFailsWith<IllegalArgumentException> { zone.getDisplayName(false, 8, en) }
        assertFailsWith<NullPointerException> { zone.getDisplayName(false, 0, null as ULocale?) }
    }
}
