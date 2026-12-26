// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import io.github.heapy.icu4k.util.MissingResourceException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class PeriodFormatterTest {
    @Test
    fun factorySnapshotsAndLimits() {
        val factory = BasicPeriodFormatterFactory.getDefault().setLocale("en")
        val past = factory.getFormatter()
        val plain = factory.setDisplayPastFuture(false).setDisplayLimit(false).getFormatter()
        val period = Period.lessThan(2f, TimeUnit.DAY)
        assertEquals("less than 2 days ago", past.format(period))
        assertEquals("2 days", plain.format(period))
        assertEquals("less than 2 days from now", past.format(period.inFuture()))
        assertSame(past, past.withLocale("en"))
        assertFailsWith<MissingResourceException> { past.withLocale("zz_ZZ") }
        assertFailsWith<IllegalArgumentException> { plain.format(period.omit(TimeUnit.DAY)) }
    }

    @Test
    fun millisecondFoldingDoesNotMutateThePeriod() {
        val formatter = BasicPeriodFormatterFactory.getDefault().setLocale("ja").setDisplayPastFuture(false).getFormatter()
        val period = Period.at(1f, TimeUnit.SECOND).and(250f, TimeUnit.MILLISECOND)
        repeat(3) { assertEquals("1.250秒", formatter.format(period)) }
        assertEquals(1f, period.getCount(TimeUnit.SECOND))
        assertEquals(250f, period.getCount(TimeUnit.MILLISECOND))
        assertNull(formatter.format(Period.at(0f, TimeUnit.SECOND)))
    }
}
