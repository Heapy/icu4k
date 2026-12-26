// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.util.Calendar
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class DateTimeFunctionFactoryTest {
    @Test
    fun timeZoneOffsetsAndMilliseconds() {
        val f = DateTimeFunctionFactory("time").create(ULocale("en"),
            mapOf("precision" to "second", "hour12" to "false", "timeZone" to "UTC"))
        val result = f.format("2000-02-29T13:14:15.7+02:30", emptyMap())!!
        assertEquals(700, (result.getInput() as Calendar).get(Calendar.MILLISECOND))
        assertEquals("13:14:15", result.toString())
        assertNull(f.format(null, emptyMap()))
    }

    @Test
    fun invalidIsoFallbackAndStrictMode() {
        val factory = DateTimeFunctionFactory("date")
        for (invalid in listOf("unspecified", "2024-13-01", "2024-01-01T00:00:00+14:30")) {
            assertEquals("{|$invalid|}", factory.create(ULocale.ROOT, emptyMap()).formatToString(invalid, emptyMap()))
            assertFailsWith<IllegalArgumentException> {
                factory.create(ULocale.ROOT, mapOf(OptUtils.ERROR_POLICY to "STRICT")).format(invalid, emptyMap())
            }
        }
    }
}
