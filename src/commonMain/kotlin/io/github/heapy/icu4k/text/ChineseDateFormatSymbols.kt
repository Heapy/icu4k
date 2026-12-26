// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2000-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.Calendar
import io.github.heapy.icu4k.util.ChineseCalendar
import io.github.heapy.icu4k.util.ULocale

@Deprecated("Use DateFormatSymbols with a Chinese calendar")
open class ChineseDateFormatSymbols : DateFormatSymbols {
    private val isLeapMonth: Array<String>

    constructor() : this(ULocale.getDefault(ULocale.Category.FORMAT))
    constructor(locale: ULocale?) : super(ChineseCalendar::class, locale) {
        isLeapMonth = leapNames()
    }
    constructor(calendar: Calendar, locale: ULocale?) : super(calendar::class, locale) {
        isLeapMonth = leapNames()
    }
    protected constructor(other: ChineseDateFormatSymbols, copyMarker: Unit) : super(other, copyMarker) {
        isLeapMonth = other.isLeapMonth
    }

    private fun leapNames(): Array<String> = arrayOf("", getLeapMonthPattern(FORMAT, WIDE)?.replace("{0}", "").orEmpty())

    open fun getLeapMonth(leap: Int): String {
        if (leap !in isLeapMonth.indices) throw IndexOutOfBoundsException(leap.toString())
        return isLeapMonth[leap]
    }

    protected override fun cloneNative(): DateFormatSymbols = ChineseDateFormatSymbols(this, Unit)

    companion object {
        private const val serialVersionUID = 6827816119783952890L
    }
}
