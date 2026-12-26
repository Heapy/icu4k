// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2000-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.Calendar
import io.github.heapy.icu4k.util.ChineseCalendar
import io.github.heapy.icu4k.util.TimeZone
import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmField
import kotlin.jvm.JvmStatic

@Deprecated("Use SimpleDateFormat with a Chinese calendar")
open class ChineseDateFormat : SimpleDateFormat {
    constructor(pattern: String?, locale: ULocale?) : this(pattern, null, locale)
    constructor(pattern: String?, override: String?, locale: ULocale?) : super(
        pattern, ChineseDateFormatSymbols(locale), ChineseCalendar(TimeZone.getDefault(), locale), locale, true, override,
    )

    protected constructor(other: ChineseDateFormat, copyMarker: Unit) : super(other, copyMarker)
    protected override fun cloneNative(): DateFormat = ChineseDateFormat(this, Unit)

    open class Field protected constructor(name: String?, calendarField: Int) : DateFormat.Field(name, calendarField) {
        protected override fun readResolve(): Any {
            if (this::class != Field::class) {
                invalidDateFormatField("A subclass of ChineseDateFormat.Field must implement readResolve.")
            }
            if (getName() == IS_LEAP_MONTH.getName()) return IS_LEAP_MONTH
            invalidDateFormatField("Unknown attribute name.")
        }

        companion object {
            private const val serialVersionUID = -5102130532751400330L
            @JvmField val IS_LEAP_MONTH = Field("is leap month", Calendar.IS_LEAP_MONTH)
            @JvmStatic fun ofCalendarField(calendarField: Int): DateFormat.Field? =
                if (calendarField == Calendar.IS_LEAP_MONTH) IS_LEAP_MONTH else DateFormat.Field.ofCalendarField(calendarField)
        }
    }

    companion object {
        private const val serialVersionUID = -4610300753104099899L
    }
}
