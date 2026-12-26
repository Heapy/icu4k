// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import kotlin.jvm.JvmField
import kotlin.jvm.JvmOverloads

open class SimpleHoliday : Holiday {
    @JvmOverloads
    constructor(month: Int, dayOfMonth: Int, name: String, startYear: Int = 0, endYear: Int = 0) :
        super(name, rangeRule(startYear, endYear, SimpleDateRule(month, dayOfMonth)))

    @JvmOverloads
    constructor(month: Int, dayOfMonth: Int, dayOfWeek: Int, name: String, startYear: Int = 0, endYear: Int = 0) :
        super(name, rangeRule(startYear, endYear, SimpleDateRule(month, dayOfMonth, kotlin.math.abs(dayOfWeek), dayOfWeek > 0)))

    companion object {
        private fun rangeRule(start: Int, end: Int, rule: DateRule): DateRule {
            if (start == 0 && end == 0) return rule
            return RangeDateRule().apply {
                if (start == 0) add(rule) else add(GregorianCalendar(start, Calendar.JANUARY, 1).getTime(), rule)
                if (end != 0) add(GregorianCalendar(end, Calendar.DECEMBER, 31).getTime(), null)
            }
        }
        @JvmField val NEW_YEARS_DAY = SimpleHoliday(Calendar.JANUARY, 1, "New Year's Day")
        @JvmField val EPIPHANY = SimpleHoliday(Calendar.JANUARY, 6, "Epiphany")
        @JvmField val MAY_DAY = SimpleHoliday(Calendar.MAY, 1, "May Day")
        @JvmField val ASSUMPTION = SimpleHoliday(Calendar.AUGUST, 15, "Assumption")
        @JvmField val ALL_SAINTS_DAY = SimpleHoliday(Calendar.NOVEMBER, 1, "All Saints' Day")
        @JvmField val ALL_SOULS_DAY = SimpleHoliday(Calendar.NOVEMBER, 2, "All Souls' Day")
        @JvmField val IMMACULATE_CONCEPTION = SimpleHoliday(Calendar.DECEMBER, 8, "Immaculate Conception")
        @JvmField val CHRISTMAS_EVE = SimpleHoliday(Calendar.DECEMBER, 24, "Christmas Eve")
        @JvmField val CHRISTMAS = SimpleHoliday(Calendar.DECEMBER, 25, "Christmas")
        @JvmField val BOXING_DAY = SimpleHoliday(Calendar.DECEMBER, 26, "Boxing Day")
        @JvmField val ST_STEPHENS_DAY = SimpleHoliday(Calendar.DECEMBER, 26, "St. Stephen's Day")
        @JvmField val NEW_YEARS_EVE = SimpleHoliday(Calendar.DECEMBER, 31, "New Year's Eve")
    }
}
