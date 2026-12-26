// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.duration.BasicDurationFormat
import io.github.heapy.icu4k.util.Date
import io.github.heapy.icu4k.util.ULocale

/** Legacy ICU period formatting. Durations and reference dates are in milliseconds. */
abstract class DurationFormat protected constructor(locale: ULocale?) : UFormat() {
    protected constructor() : this(null)

    init { setLocale(locale, locale) }

    abstract override fun format(input: Any?, output: StringBuilder?, position: FormatFieldPosition?): StringBuilder
    override fun parseObject(source: String?, position: ParsePosition?): Any? = throw UnsupportedOperationException()
    abstract fun formatDurationFromNowTo(targetDate: Date): String?
    abstract fun formatDurationFromNow(duration: Long): String?
    abstract fun formatDurationFrom(duration: Long, referenceDate: Long): String?

    companion object {
        private const val serialVersionUID = -2076961954727774282L
        fun getInstance(locale: ULocale): DurationFormat = BasicDurationFormat.getInstance(locale)
    }
}

/** XML Schema duration fields. Null omits a unit, while zero retains an explicitly present unit. */
data class XmlDuration(
    val years: Int? = null,
    val months: Int? = null,
    val days: Int? = null,
    val hours: Int? = null,
    val minutes: Int? = null,
    val seconds: Double? = null,
    val negative: Boolean = false,
) {
    init {
        require(years != null || months != null || days != null || hours != null || minutes != null || seconds != null)
        require((years ?: 0) >= 0 && (months ?: 0) >= 0 && (days ?: 0) >= 0 && (hours ?: 0) >= 0 && (minutes ?: 0) >= 0)
        require(seconds == null || seconds.isFinite() && seconds >= 0)
    }
}

internal expect fun hostXmlDuration(value: Any?): XmlDuration?
