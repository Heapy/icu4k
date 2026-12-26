// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import io.github.heapy.icu4k.impl.duration.impl.DataRecord.ECountVariant
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EMilliSupport
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.ESeparatorVariant
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.ETimeDirection
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.ETimeLimit
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EUnitVariant
import io.github.heapy.icu4k.impl.duration.impl.PeriodFormatterData
import io.github.heapy.icu4k.impl.duration.impl.PeriodFormatterDataService
import io.github.heapy.icu4k.impl.duration.impl.ResourceBasedPeriodFormatterDataService
import io.github.heapy.icu4k.util.ULocale

interface PeriodFormatter {
    fun format(period: Period): String?
    fun withLocale(localeName: String): PeriodFormatter
}

interface PeriodFormatterFactory {
    fun setLocale(localeName: String): PeriodFormatterFactory
    fun setDisplayLimit(display: Boolean): PeriodFormatterFactory
    fun setDisplayPastFuture(display: Boolean): PeriodFormatterFactory
    fun setSeparatorVariant(variant: Int): PeriodFormatterFactory
    fun setUnitVariant(variant: Int): PeriodFormatterFactory
    fun setCountVariant(variant: Int): PeriodFormatterFactory
    fun getFormatter(): PeriodFormatter
}

private data class PeriodOptions(
    val limit: Boolean = true,
    val direction: Boolean = true,
    val separator: Int = ESeparatorVariant.FULL,
    val unit: Int = EUnitVariant.PLURALIZED,
    val count: Int = ECountVariant.INTEGER,
)

class BasicPeriodFormatterFactory internal constructor(private val service: PeriodFormatterDataService) : PeriodFormatterFactory {
    private var locale = ULocale.getDefault().toString()
    private var data: PeriodFormatterData? = null
    private var options = PeriodOptions()

    override fun setLocale(localeName: String) = apply {
        locale = localeName
        data = null
    }
    override fun setDisplayLimit(display: Boolean) = apply { options = options.copy(limit = display) }
    override fun setDisplayPastFuture(display: Boolean) = apply { options = options.copy(direction = display) }
    override fun setSeparatorVariant(variant: Int) = apply { options = options.copy(separator = variant.toByte().toInt()) }
    override fun setUnitVariant(variant: Int) = apply { options = options.copy(unit = variant.toByte().toInt()) }
    override fun setCountVariant(variant: Int) = apply { options = options.copy(count = variant.toByte().toInt()) }
    fun getDisplayLimit(): Boolean = options.limit
    fun getDisplayPastFuture(): Boolean = options.direction
    fun getSeparatorVariant(): Int = options.separator
    fun getUnitVariant(): Int = options.unit
    fun getCountVariant(): Int = options.count

    override fun getFormatter(): PeriodFormatter {
        val record = data ?: service.get(locale).also { data = it }
        return BasicPeriodFormatter(service, locale, record, options)
    }

    companion object {
        fun getDefault(): BasicPeriodFormatterFactory = BasicPeriodFormatterFactory(ResourceBasedPeriodFormatterDataService.getInstance())
    }
}

private class BasicPeriodFormatter(
    private val service: PeriodFormatterDataService,
    private val locale: String,
    private val data: PeriodFormatterData,
    private val options: PeriodOptions,
) : PeriodFormatter {
    override fun withLocale(localeName: String): PeriodFormatter = if (localeName == locale) this
        else BasicPeriodFormatter(service, localeName, service.get(localeName), options)

    override fun format(period: Period): String? {
        require(period.isSet()) { "period is not set" }
        val counts = period.copyCounts()
        val threshold = if (data.allowZero()) 0 else 1
        var mask = 0
        for (i in counts.indices) if (counts[i] > threshold) mask = mask or (1 shl i)
        if (mask == 0 && !data.allowZero()) return null

        val sec = TimeUnit.SECOND.ordinal
        val ms = TimeUnit.MILLISECOND.ordinal
        fun present(i: Int) = mask and (1 shl i) != 0
        val combine = present(ms) && (data.useMilliseconds() == EMilliSupport.NO ||
            data.useMilliseconds() == EMilliSupport.WITH_SECONDS && present(sec))
        if (combine) {
            if (!present(sec)) counts[sec] = 1
            counts[sec] += (counts[ms] - 1) / 1000
            mask = (mask or (1 shl sec)) and (1 shl ms).inv()
        }

        val first = counts.indices.firstOrNull { present(it) } ?: counts.size
        val last = counts.indices.lastOrNull { present(it) } ?: counts.lastIndex
        val zero = (first..last).none { present(it) && counts[it] > 1 }
        val limit = if (zero || !options.limit) ETimeLimit.NOLIMIT else period.timeLimit
        val direction = when {
            zero || !options.direction -> ETimeDirection.NODIRECTION
            period.isInFuture() -> ETimeDirection.FUTURE
            else -> ETimeDirection.PAST
        }

        val result = StringBuilder()
        var digitPrefix = data.appendPrefix(limit, direction, result)
        val separators = options.separator != ESeparatorVariant.NONE
        var skipped = false
        var i = first
        while (i <= last) {
            if (skipped) data.appendSkippedUnit(result)
            val wasSkipped = skipped || i == first
            var next = i + 1
            while (next < last && !present(next)) next++
            val unit = TimeUnit.units[i]
            val variant = when {
                i != last -> ECountVariant.INTEGER
                combine -> ECountVariant.DECIMAL3
                else -> options.count
            }
            val requiresSkip = data.appendUnit(
                unit, counts[i] - 1, variant, options.unit, separators, digitPrefix,
                first != last, i == last, wasSkipped, result,
            )
            skipped = next > i + 1 || requiresSkip
            digitPrefix = separators && next <= last && data.appendUnitSeparator(
                unit, options.separator == ESeparatorVariant.FULL, i == first, next == last, result,
            )
            i = next
        }
        data.appendSuffix(limit, direction, result)
        return result.toString()
    }
}
