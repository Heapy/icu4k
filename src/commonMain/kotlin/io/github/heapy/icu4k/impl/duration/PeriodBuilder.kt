// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2011, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EMilliSupport
import io.github.heapy.icu4k.impl.duration.impl.PeriodFormatterDataService
import io.github.heapy.icu4k.util.TimeZone
import kotlin.math.floor

interface PeriodBuilder {
    fun create(duration: Long): Period
    fun createWithReferenceDate(duration: Long, referenceDate: Long): Period
    fun withLocale(localeName: String): PeriodBuilder?
    fun withTimeZone(timeZone: TimeZone): PeriodBuilder
}

interface PeriodBuilderFactory {
    fun setAvailableUnitRange(minUnit: TimeUnit, maxUnit: TimeUnit): PeriodBuilderFactory
    fun setUnitIsAvailable(unit: TimeUnit, available: Boolean): PeriodBuilderFactory
    fun setMaxLimit(maxLimit: Float): PeriodBuilderFactory
    fun setMinLimit(minLimit: Float): PeriodBuilderFactory
    fun setAllowZero(allow: Boolean): PeriodBuilderFactory
    fun setWeeksAloneOnly(aloneOnly: Boolean): PeriodBuilderFactory
    fun setAllowMilliseconds(allow: Boolean): PeriodBuilderFactory
    fun setLocale(localeName: String): PeriodBuilderFactory
    fun setTimeZone(timeZone: TimeZone): PeriodBuilderFactory
    fun getFixedUnitBuilder(unit: TimeUnit): PeriodBuilder?
    fun getSingleUnitBuilder(): PeriodBuilder?
    fun getOneOrTwoUnitBuilder(): PeriodBuilder?
    fun getMultiUnitBuilder(unitCount: Int): PeriodBuilder?
}

private val TimeUnit.bit: Int get() = 1 shl ordinal

private data class BuilderSettings(
    val service: PeriodFormatterDataService,
    val units: Int = 0xff,
    val maxLimit: Int = 0,
    val minLimit: Int = 0,
    val allowZero: Boolean = true,
    val weeksAlone: Boolean = false,
    val allowMillis: Boolean = true,
) {
    val effectiveUnits: Int get() = if (allowMillis) units else units and TimeUnit.MILLISECOND.bit.inv()

    fun localized(locale: String): BuilderSettings {
        val data = service.get(locale)
        return copy(
            allowZero = data.allowZero(),
            weeksAlone = data.weeksAloneOnly(),
            allowMillis = data.useMilliseconds() != EMilliSupport.NO,
        )
    }

    // Split thousandths before multiplying to keep both products within Long.
    fun limited(duration: Long, smallest: TimeUnit): Period? {
        if (maxLimit > 0) {
            val largest = TimeUnit.units[units.countTrailingZeroBits()]
            val bound = maxLimit / 1000 * largest.duration + maxLimit % 1000 * largest.duration / 1000
            if (duration > bound) return Period.moreThan(maxLimit / 1000f, largest)
        }
        if (minLimit > 0) {
            val limit = if (units == effectiveUnits) minLimit else maxOf(1000L, minLimit / smallest.duration).toInt()
            val bound = limit / 1000 * smallest.duration + (limit % 1000 * smallest.duration + 999) / 1000
            if (duration < bound) return Period.lessThan(limit / 1000f, smallest)
        }
        return null
    }
}

internal class BasicPeriodBuilderFactory(service: PeriodFormatterDataService) : PeriodBuilderFactory {
    private var settings = BuilderSettings(service)

    override fun setAvailableUnitRange(minUnit: TimeUnit, maxUnit: TimeUnit) = apply {
        require(maxUnit.ordinal <= minUnit.ordinal) { "range $minUnit to $maxUnit is empty" }
        settings = settings.copy(units = (minUnit.bit shl 1) - maxUnit.bit)
    }

    override fun setUnitIsAvailable(unit: TimeUnit, available: Boolean) = apply {
        settings = settings.copy(units = if (available) settings.units or unit.bit else settings.units and unit.bit.inv())
    }

    override fun setMaxLimit(maxLimit: Float) = apply {
        settings = settings.copy(maxLimit = (maxLimit * 1000).toInt().coerceAtLeast(0))
    }

    override fun setMinLimit(minLimit: Float) = apply {
        settings = settings.copy(minLimit = (minLimit * 1000).toInt().coerceAtLeast(0))
    }

    override fun setAllowZero(allow: Boolean) = apply { settings = settings.copy(allowZero = allow) }
    override fun setWeeksAloneOnly(aloneOnly: Boolean) = apply { settings = settings.copy(weeksAlone = aloneOnly) }
    override fun setAllowMilliseconds(allow: Boolean) = apply { settings = settings.copy(allowMillis = allow) }
    override fun setLocale(localeName: String) = apply { settings = settings.localized(localeName) }
    override fun setTimeZone(timeZone: TimeZone) = this

    override fun getFixedUnitBuilder(unit: TimeUnit): PeriodBuilder? = builder(Mode.FIXED, unit)
    override fun getSingleUnitBuilder(): PeriodBuilder? = builder(Mode.SINGLE)
    override fun getOneOrTwoUnitBuilder(): PeriodBuilder? = builder(Mode.ONE_OR_TWO)
    override fun getMultiUnitBuilder(unitCount: Int): PeriodBuilder? =
        if (unitCount < 1) null else builder(Mode.MULTI, count = unitCount)

    private fun builder(mode: Mode, fixed: TimeUnit? = null, count: Int = 1): PeriodBuilder? {
        val available = settings.effectiveUnits
        if (available == 0 || fixed != null && fixed.bit and available == 0) return null
        return ApproximateBuilder(settings, mode, fixed, count)
    }
}

private enum class Mode { FIXED, SINGLE, ONE_OR_TWO, MULTI }

/** ICU's basic builders approximate calendar units independently of the date and time zone. */
private class ApproximateBuilder(
    private val settings: BuilderSettings,
    private val mode: Mode,
    private val fixed: TimeUnit?,
    private val count: Int,
) : PeriodBuilder {
    private val units = TimeUnit.units.filter { settings.effectiveUnits and it.bit != 0 }
    private val smallest = units.lastOrNull() ?: TimeUnit.SECOND

    override fun withLocale(localeName: String): PeriodBuilder? {
        val updated = settings.localized(localeName)
        if (settings == updated) return this
        if (fixed != null && fixed.bit and updated.effectiveUnits == 0) return null
        return ApproximateBuilder(updated, mode, fixed, count)
    }

    override fun withTimeZone(timeZone: TimeZone) = this
    override fun create(duration: Long): Period = createWithReferenceDate(duration, 0L)

    override fun createWithReferenceDate(duration: Long, referenceDate: Long): Period {
        val magnitude = if (duration == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(duration)
        return (settings.limited(magnitude, smallest) ?: build(magnitude)).inPast(duration < 0)
    }

    private fun build(duration: Long): Period {
        if (fixed != null) return Period.at((duration.toDouble() / fixed.duration).toFloat(), fixed)
        val start = units.indexOfFirst { duration >= it.duration }
        if (start < 0) return Period.lessThan(1f, smallest)
        val first = units[start]
        val amount = duration.toDouble() / first.duration
        if (mode == Mode.SINGLE || mode == Mode.ONE_OR_TWO && amount >= 2.0) return Period.at(amount.toFloat(), first)
        if (mode == Mode.ONE_OR_TWO) {
            val one = Period.at(1f, first)
            val second = units.getOrNull(start + 1) ?: return one
            val remainder = duration - first.duration
            if (remainder < second.duration) return one
            return one.and((remainder.toDouble() / second.duration).toFloat(), second)
        }
        var result: Period? = null
        var remaining = duration
        for (i in 0 until minOf(count, units.size - start)) {
            val unit = units[start + i]
            var value = remaining.toDouble() / unit.duration
            if (i < count - 1) {
                value = floor(value)
                remaining -= (value * unit.duration).toLong()
            }
            result = result?.and(value.toFloat(), unit) ?: Period.at(value.toFloat(), unit)
        }
        return checkNotNull(result)
    }
}
