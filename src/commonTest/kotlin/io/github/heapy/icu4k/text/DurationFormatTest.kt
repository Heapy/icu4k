// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.duration.BasicDurationFormat
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class DurationFormatTest {
    private val format = DurationFormat.getInstance(ULocale.ENGLISH)

    @Test
    fun metadataAndAppendProtocol() {
        assertEquals(ULocale.ENGLISH, format.getLocale(ULocale.ACTUAL_LOCALE))
        assertEquals(ULocale.ENGLISH, format.getLocale(ULocale.VALID_LOCALE))
        val buffer = StringBuilder("wait ")
        assertSame(buffer, format.format(2_000L, buffer, null))
        assertEquals("wait 2 seconds from now", buffer.toString())
        assertEquals("2 seconds ago", (format.clone() as DurationFormat).format(-2_000L))
        assertFailsWith<IllegalArgumentException> { format.format("PT1S") }
        assertFailsWith<UnsupportedOperationException> { format.parseObject("1 hour", ParsePosition(0)) }
    }

    @Test
    fun xmlFieldsAndFractionalSeconds() {
        val fields = XmlDuration(years = 0, days = 2, hours = 0, minutes = 5, seconds = 1.5, negative = true)
        assertEquals("2 days, 0 hours, 5 minutes, 1 second, and 500 milliseconds", format.format(fields))
        assertEquals("1 year and 2 months", format.format(XmlDuration(years = 1, months = 2)))
        assertEquals("1 day and 0 seconds", format.format(XmlDuration(days = 1, seconds = 0.0)))
        assertEquals("500 milliseconds", format.format(XmlDuration(seconds = 0.5)))
        assertEquals("less than 1 millisecond from now", format.format(XmlDuration(seconds = 0.0)))
        assertEquals("1 second and 500 milliseconds", (format as BasicDurationFormat).formatDuration(XmlDuration(seconds = 1.5)))
        assertFailsWith<IllegalArgumentException> { XmlDuration() }
        assertFailsWith<IllegalArgumentException> { XmlDuration(seconds = -1.0) }
        assertFailsWith<IllegalArgumentException> { XmlDuration(seconds = Double.NaN) }
    }
}
