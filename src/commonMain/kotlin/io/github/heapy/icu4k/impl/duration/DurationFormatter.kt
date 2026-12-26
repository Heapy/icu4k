// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import io.github.heapy.icu4k.impl.duration.impl.PeriodFormatterDataService
import io.github.heapy.icu4k.impl.duration.impl.ResourceBasedPeriodFormatterDataService
import io.github.heapy.icu4k.util.Date
import io.github.heapy.icu4k.util.TimeZone
import io.github.heapy.icu4k.util.ULocale
import kotlin.time.Clock

interface PeriodFormatterService {
    fun newDurationFormatterFactory(): DurationFormatterFactory
    fun newPeriodFormatterFactory(): PeriodFormatterFactory
    fun newPeriodBuilderFactory(): PeriodBuilderFactory
    fun getAvailableLocaleNames(): Collection<String>
}

class BasicPeriodFormatterService(private val data: PeriodFormatterDataService) : PeriodFormatterService {
    override fun newDurationFormatterFactory(): DurationFormatterFactory = BasicDurationFormatterFactory(this)
    override fun newPeriodFormatterFactory(): PeriodFormatterFactory = BasicPeriodFormatterFactory(data)
    override fun newPeriodBuilderFactory(): PeriodBuilderFactory = BasicPeriodBuilderFactory(data)
    override fun getAvailableLocaleNames(): Collection<String> = data.getAvailableLocales()

    companion object {
        private val singleton by lazy {
            BasicPeriodFormatterService(ResourceBasedPeriodFormatterDataService.getInstance())
        }
        fun getInstance(): BasicPeriodFormatterService = singleton
    }
}

interface DurationFormatter {
    fun formatDurationFromNowTo(targetDate: Date): String?
    fun formatDurationFromNow(duration: Long): String?
    fun formatDurationFrom(duration: Long, referenceDate: Long): String?
    fun withLocale(localeName: String): DurationFormatter
    fun withTimeZone(timeZone: TimeZone): DurationFormatter
}

interface DateFormatter {
    fun format(date: Date): String?
    fun format(date: Long): String?
    fun withLocale(localeName: String): DateFormatter
    fun withTimeZone(timeZone: TimeZone): DateFormatter
}

interface DurationFormatterFactory {
    fun setPeriodFormatter(formatter: PeriodFormatter?): DurationFormatterFactory
    fun setPeriodBuilder(builder: PeriodBuilder?): DurationFormatterFactory
    fun setFallback(fallback: DateFormatter?): DurationFormatterFactory
    fun setFallbackLimit(fallbackLimit: Long): DurationFormatterFactory
    fun setLocale(localeName: String): DurationFormatterFactory
    fun setTimeZone(timeZone: TimeZone): DurationFormatterFactory
    fun getFormatter(): DurationFormatter
}

internal class BasicDurationFormatterFactory(private val service: PeriodFormatterService) : DurationFormatterFactory {
    private var locale = ULocale.getDefault().toString()
    private var zone = TimeZone.getDefault()
    private var formatter: PeriodFormatter? = null
    private var builder: PeriodBuilder? = null
    private var fallback: DateFormatter? = null
    private var limit = 0L
    private var cached: DurationFormatter? = null

    override fun setPeriodFormatter(formatter: PeriodFormatter?) = apply {
        if (this.formatter !== formatter) {
            this.formatter = formatter
            cached = null
        }
    }

    override fun setPeriodBuilder(builder: PeriodBuilder?) = apply {
        if (this.builder !== builder) {
            this.builder = builder
            cached = null
        }
    }

    override fun setFallback(fallback: DateFormatter?) = apply {
        if (this.fallback != fallback) {
            this.fallback = fallback
            cached = null
        }
    }

    override fun setFallbackLimit(fallbackLimit: Long) = apply {
        val updated = fallbackLimit.coerceAtLeast(0)
        if (limit != updated) {
            limit = updated
            cached = null
        }
    }

    override fun setLocale(localeName: String) = apply {
        if (locale != localeName) {
            val nextBuilder = builder?.withLocale(localeName)
            val nextFormatter = formatter?.withLocale(localeName)
            locale = localeName
            builder = nextBuilder
            formatter = nextFormatter
            cached = null
        }
    }

    override fun setTimeZone(timeZone: TimeZone) = apply {
        if (zone != timeZone) {
            builder = builder?.withTimeZone(timeZone)
            zone = timeZone
            cached = null
        }
    }

    fun getPeriodFormatter(): PeriodFormatter = formatter
        ?: service.newPeriodFormatterFactory().setLocale(locale).getFormatter().also { formatter = it }
    fun getPeriodBuilder(): PeriodBuilder = builder
        ?: checkNotNull(service.newPeriodBuilderFactory().setLocale(locale).setTimeZone(zone).getSingleUnitBuilder())
            .also { builder = it }
    fun getFallback(): DateFormatter? = fallback
    fun getFallbackLimit(): Long = if (fallback == null) 0L else limit
    fun getLocaleName(): String = locale
    fun getTimeZone(): TimeZone = zone

    override fun getFormatter(): DurationFormatter {
        cached?.let { return it }
        fallback = fallback?.withLocale(locale)?.withTimeZone(zone)
        return BasicDurationFormatter(getPeriodFormatter(), getPeriodBuilder(), fallback, limit, locale, zone)
            .also { cached = it }
    }
}

internal class BasicDurationFormatter(
    private val formatter: PeriodFormatter,
    private val builder: PeriodBuilder,
    private val fallback: DateFormatter?,
    private val limit: Long,
    private val locale: String? = null,
    private val zone: TimeZone? = null,
) : DurationFormatter {
    override fun formatDurationFromNowTo(targetDate: Date): String? {
        val now = Clock.System.now().toEpochMilliseconds()
        return formatDurationFrom(targetDate.getTime() - now, now)
    }

    override fun formatDurationFromNow(duration: Long): String? =
        formatDurationFrom(duration, Clock.System.now().toEpochMilliseconds())

    override fun formatDurationFrom(duration: Long, referenceDate: Long): String? {
        if (fallback != null && limit > 0 && (duration >= limit || duration <= -limit)) {
            fallback.format(referenceDate + duration)?.let { return it }
        }
        val period = builder.createWithReferenceDate(duration, referenceDate)
        require(period.isSet()) { "period is not set" }
        return formatter.format(period)
    }

    override fun withLocale(localeName: String): DurationFormatter {
        if (locale == localeName) return this
        return BasicDurationFormatter(
            formatter.withLocale(localeName),
            requireNotNull(builder.withLocale(localeName)) { "Unit unavailable for $localeName" },
            fallback?.withLocale(localeName), limit, localeName, zone,
        )
    }

    override fun withTimeZone(timeZone: TimeZone): DurationFormatter {
        if (zone == timeZone) return this
        return BasicDurationFormatter(
            formatter, builder.withTimeZone(timeZone), fallback?.withTimeZone(timeZone), limit, locale, timeZone,
        )
    }
}
