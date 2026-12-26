// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2013, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import io.github.heapy.icu4k.text.DurationFormat
import io.github.heapy.icu4k.text.FormatFieldPosition
import io.github.heapy.icu4k.text.XmlDuration
import io.github.heapy.icu4k.text.hostXmlDuration
import io.github.heapy.icu4k.util.Date
import io.github.heapy.icu4k.util.ULocale
import kotlin.math.floor

open class BasicDurationFormat private constructor(
    private val locale: ULocale,
    private val explicit: Boolean,
) : DurationFormat(if (explicit) locale else null) {
    constructor() : this(ULocale.getDefault(), false)
    constructor(locale: ULocale) : this(locale, true)

    @kotlin.jvm.Transient
    private val formatter = BasicPeriodFormatterService.getInstance().newDurationFormatterFactory()
        .setLocale(locale.getName()).getFormatter()
    @kotlin.jvm.Transient
    private val plain = BasicPeriodFormatterService.getInstance().newPeriodFormatterFactory()
        .setDisplayPastFuture(false).setLocale(locale.getName()).getFormatter()

    override fun format(input: Any?, output: StringBuilder?, position: FormatFieldPosition?): StringBuilder {
        val result = when (input) {
            is Long -> formatDurationFromNow(input)
            is Date -> formatDurationFromNowTo(input)
            else -> formatDuration(input)
        }
        return output!!.append(result)
    }

    override fun formatDurationFrom(duration: Long, referenceDate: Long) =
        formatter.formatDurationFrom(duration, referenceDate)
    override fun formatDurationFromNow(duration: Long) = formatter.formatDurationFromNow(duration)
    override fun formatDurationFromNowTo(targetDate: Date) = formatter.formatDurationFromNowTo(targetDate)

    fun formatDuration(obj: Any?): String? {
        val value = obj as? XmlDuration ?: hostXmlDuration(obj)
            ?: throw IllegalArgumentException("Cannot format given Object as a Duration")
        var period: Period? = null
        fun add(number: Float?, unit: TimeUnit) {
            if (number == null || number == 0f && period == null) return
            period = period?.and(number, unit) ?: Period.at(number, unit)
        }
        add(value.years?.toFloat(), TimeUnit.YEAR)
        add(value.months?.toFloat(), TimeUnit.MONTH)
        add(value.days?.toFloat(), TimeUnit.DAY)
        add(value.hours?.toFloat(), TimeUnit.HOUR)
        add(value.minutes?.toFloat(), TimeUnit.MINUTE)
        value.seconds?.let {
            val seconds = it.toFloat()
            val whole = floor(seconds)
            add(whole, TimeUnit.SECOND)
            val milliseconds = (seconds.toDouble() - whole) * 1000
            if (milliseconds > 0) add(milliseconds.toFloat(), TimeUnit.MILLISECOND)
        }
        return plain.format(period?.inPast(value.negative) ?: return formatDurationFromNow(0L))
    }

    public override fun clone(): Any = cloneHost() ?: BasicDurationFormat(locale, explicit)
    private fun readResolve(): Any = BasicDurationFormat(locale, explicit)

    companion object {
        private const val serialVersionUID = -3146984141909457700L
        fun getInstance(locale: ULocale): BasicDurationFormat = BasicDurationFormat(locale)
    }
}
