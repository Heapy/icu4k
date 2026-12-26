// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import io.github.heapy.icu4k.impl.duration.impl.ResourceBasedPeriodFormatterDataService
import io.github.heapy.icu4k.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class PeriodBuilderTest {
    private val factory = BasicPeriodBuilderFactory(ResourceBasedPeriodFormatterDataService.getInstance())

    @Test
    fun availableUnitsAndImmutableSnapshots() {
        assertFailsWith<IllegalArgumentException> { factory.setAvailableUnitRange(TimeUnit.YEAR, TimeUnit.DAY) }
        factory.setAvailableUnitRange(TimeUnit.SECOND, TimeUnit.HOUR).setUnitIsAvailable(TimeUnit.MINUTE, false)
        val pair = factory.getMultiUnitBuilder(2)!!
        assertNull(factory.getFixedUnitBuilder(TimeUnit.MINUTE))
        assertNull(factory.getMultiUnitBuilder(0))
        factory.setAvailableUnitRange(TimeUnit.MILLISECOND, TimeUnit.MILLISECOND).setAllowMilliseconds(false)
        assertNull(factory.getSingleUnitBuilder())
        assertNull(factory.getOneOrTwoUnitBuilder())
        assertNull(factory.getMultiUnitBuilder(2))
        assertEquals(Period.at(1f, TimeUnit.HOUR).and(100.5f, TimeUnit.SECOND), pair.create(-3_700_500))
        assertSame(pair, pair.withTimeZone(TimeZone.getDefault()))
        assertEquals(pair.create(0), pair.createWithReferenceDate(0, Long.MAX_VALUE))
    }

    @Test
    fun positiveDurationsStayInTheFutureForAllMagnitudes() {
        val pair = factory.getOneOrTwoUnitBuilder()!!
        assertEquals(Period.at(2f, TimeUnit.HOUR).inFuture(), pair.create(7_200_000))
        assertEquals(Period.at(1f, TimeUnit.HOUR).and(30f, TimeUnit.MINUTE).inFuture(), pair.create(5_400_000))
        assertEquals(Period.at(1f, TimeUnit.HOUR), pair.create(-3_610_000))
        assertEquals(Period.lessThan(1f, TimeUnit.MILLISECOND).inFuture(), pair.create(0))
    }

    @Test
    fun limitsAreStrictCanBeClearedAndHandleLargeDurations() {
        factory.setAvailableUnitRange(TimeUnit.SECOND, TimeUnit.HOUR).setMinLimit(1f).setMaxLimit(1.5f)
        val limited = factory.getSingleUnitBuilder()!!
        factory.setMaxLimit(0f).setMinLimit(0f)
        assertEquals(Period.lessThan(1f, TimeUnit.SECOND), limited.create(-999))
        assertEquals(Period.at(1f, TimeUnit.SECOND), limited.create(-1000))
        assertEquals(Period.at(1.5f, TimeUnit.HOUR), limited.create(-5_400_000))
        assertEquals(Period.moreThan(1.5f, TimeUnit.HOUR), limited.create(Long.MIN_VALUE))
        assertEquals(Period.moreThan(1.5f, TimeUnit.HOUR).inFuture(), limited.create(Long.MAX_VALUE))
        assertEquals(Period.at(2f, TimeUnit.HOUR), factory.getSingleUnitBuilder()!!.create(-7_200_000))
        assertEquals(Period.at(0.5f, TimeUnit.SECOND), factory.getFixedUnitBuilder(TimeUnit.SECOND)!!.create(-500))
    }

    @Test
    fun disabledMillisecondsChangeMinimumUnit() {
        factory.setMinLimit(2500f).setAllowMilliseconds(false)
        val single = factory.getSingleUnitBuilder()!!
        assertEquals(Period.lessThan(2.5f, TimeUnit.SECOND).inFuture(), single.create(2499))
        assertEquals(Period.at(2.5f, TimeUnit.SECOND).inFuture(), single.create(2500))
        assertEquals(Period.lessThan(2500f, TimeUnit.MILLISECOND).inFuture(), single.withLocale("en")!!.create(1))
    }
}
