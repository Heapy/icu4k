// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import io.github.heapy.icu4k.util.Date
import io.github.heapy.icu4k.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class DurationFormatterTest {
    private val service = BasicPeriodFormatterService.getInstance()

    private data class Fallback(val locale: String = "", val zone: String? = null) : DateFormatter {
        override fun format(date: Date) = format(date.getTime())
        override fun format(date: Long) = "$locale/$zone/$date"
        override fun withLocale(localeName: String) = copy(locale = localeName)
        override fun withTimeZone(timeZone: TimeZone) = copy(zone = timeZone.getID())
    }

    @Test
    fun absoluteThresholdIncludesBothEndpoints() {
        val utc = TimeZone.getTimeZone("UTC")
        val factory = service.newDurationFormatterFactory().setLocale("en").setTimeZone(utc)
            .setFallback(Fallback()).setFallbackLimit(3000)
        val f = factory.getFormatter()
        assertSame(f, factory.getFormatter())
        assertSame(f, f.withLocale("en").withTimeZone(utc))
        assertEquals("2 seconds ago", f.formatDurationFrom(-2999, 5000))
        assertEquals("en/UTC/2000", f.formatDurationFrom(-3000, 5000))
        assertEquals("en/UTC/8000", f.formatDurationFrom(3000, 5000))
        assertEquals("en/UTC/0", f.formatDurationFromNowTo(Date(0)))
        val updated = f.withLocale("fr").withTimeZone(TimeZone.getTimeZone("Europe/Paris"))
        assertEquals("fr/Europe/Paris/3000", updated.formatDurationFrom(3000, 0))
        assertEquals("en/UTC/3000", f.formatDurationFrom(3000, 0))
        assertEquals("3 seconds from now", factory.setFallbackLimit(-1).getFormatter().formatDurationFromNow(3000))
        assertNotSame(f, factory.getFormatter())
    }

    @Test
    fun replaceComponentsWithoutAffectingEarlierFormatters() {
        val factory = service.newDurationFormatterFactory().setLocale("en")
        val single = factory.getFormatter()
        val two = service.newPeriodBuilderFactory().setLocale("en").getMultiUnitBuilder(2)
        val plain = service.newPeriodFormatterFactory().setLocale("en").setDisplayPastFuture(false).getFormatter()
        val custom = factory.setPeriodBuilder(two).setPeriodFormatter(plain).getFormatter()
        assertEquals("2 minutes ago", single.formatDurationFrom(-150_000, 0))
        assertEquals("2 minutes and 30 seconds", custom.formatDurationFrom(-150_000, 0))
        assertEquals("2 minutes ago", factory.setPeriodBuilder(null).setPeriodFormatter(null)
            .getFormatter().formatDurationFrom(-150_000, 0))
    }
}
