// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PeriodTest {
    @Test
    fun omittedAndExplicitZeroDiffer() {
        val zero = Period.at(0f, TimeUnit.MINUTE)
        val omitted = zero.omit(TimeUnit.MINUTE)
        assertTrue(zero.isSet(TimeUnit.MINUTE))
        assertFalse(omitted.isSet())
        assertEquals(0f, omitted.getCount(TimeUnit.MINUTE))
        assertEquals(zero, omitted.and(0f, TimeUnit.MINUTE))
        assertSame(zero, zero.and(0f, TimeUnit.MINUTE))
        assertFailsWith<IllegalArgumentException> { zero.and(-1f, TimeUnit.HOUR) }
    }

    @Test
    fun directionLimitAndCountsAreIndependent() {
        val period = Period.lessThan(1.2349f, TimeUnit.HOUR).inFuture()
        val future = period.and(30f, TimeUnit.MINUTE).moreThan()
        assertTrue(future.isMoreThan())
        assertTrue(period.isLessThan())
        assertTrue(future.isInFuture())
        assertTrue(future.inPast().isInPast())
        assertFalse(period.isSet(TimeUnit.MINUTE))
        assertEquals(1.234f, period.getCount(TimeUnit.HOUR))
        assertSame(TimeUnit.YEAR, TimeUnit.MONTH.larger())
        assertNull(TimeUnit.YEAR.larger())
        assertNull(TimeUnit.MILLISECOND.smaller())
        assertEquals(7, TimeUnit.MILLISECOND.ordinal())
    }
}
