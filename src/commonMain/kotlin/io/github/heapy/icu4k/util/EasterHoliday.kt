// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2014, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import kotlin.jvm.JvmField

open class EasterHoliday(daysAfter: Int, orthodox: Boolean, name: String) : Holiday(name, EasterRule(daysAfter, orthodox)) {
    constructor(name: String) : this(0, false, name)
    constructor(daysAfter: Int, name: String) : this(daysAfter, false, name)

    companion object {
        @JvmField val SHROVE_TUESDAY = EasterHoliday(-48, "Shrove Tuesday")
        @JvmField val ASH_WEDNESDAY = EasterHoliday(-47, "Ash Wednesday")
        @JvmField val PALM_SUNDAY = EasterHoliday(-7, "Palm Sunday")
        @JvmField val MAUNDY_THURSDAY = EasterHoliday(-3, "Maundy Thursday")
        @JvmField val GOOD_FRIDAY = EasterHoliday(-2, "Good Friday")
        @JvmField val EASTER_SUNDAY = EasterHoliday(0, "Easter Sunday")
        @JvmField val EASTER_MONDAY = EasterHoliday(1, "Easter Monday")
        @JvmField val ASCENSION = EasterHoliday(39, "Ascension")
        @JvmField val PENTECOST = EasterHoliday(49, "Pentecost")
        @JvmField val WHIT_SUNDAY = EasterHoliday(49, "Whit Sunday")
        @JvmField val WHIT_MONDAY = EasterHoliday(50, "Whit Monday")
        @JvmField val CORPUS_CHRISTI = EasterHoliday(60, "Corpus Christi")
    }
}

internal class EasterRule(private val daysAfter: Int, orthodox: Boolean) : DateRule {
    private val prototype = GregorianCalendar().apply {
        if (orthodox) setGregorianChange(Date(Long.MAX_VALUE))
    }

    override fun firstAfter(start: Date): Date? = firstBetween(start, null)

    override fun firstBetween(start: Date, end: Date?): Date? {
        val calendar = prototype.clone()
        var result = compute(start, calendar)
        if (result.before(start)) {
            calendar.setTime(start)
            calendar.get(Calendar.YEAR)
            calendar.add(Calendar.YEAR, 1)
            result = compute(calendar.getTime(), calendar)
        }
        return result.takeIf { end == null || it.before(end) }
    }

    override fun isOn(date: Date): Boolean {
        val calendar = prototype.clone()
        calendar.setTime(date)
        val day = calendar.get(Calendar.DAY_OF_YEAR)
        calendar.setTime(compute(date, calendar))
        return calendar.get(Calendar.DAY_OF_YEAR) == day
    }

    private fun compute(date: Date, cal: GregorianCalendar): Date {
        cal.setTime(date)
        val year = cal.get(Calendar.YEAR)
        val g = year % 19
        val i: Int
        val j: Int
        if (cal.getTime().after(cal.getGregorianChange())) {
            val c = year / 100
            val h = (c - c / 4 - (8 * c + 13) / 25 + 19 * g + 15) % 30
            i = h - (h / 28) * (1 - (h / 28) * (29 / (h + 1)) * ((21 - g) / 11))
            j = (year + year / 4 + i + 2 - c + c / 4) % 7
        } else {
            i = (19 * g + 15) % 30
            j = (year + year / 4 + i) % 7
        }
        val difference = i - j
        val month = 3 + (difference + 40) / 44
        val day = difference + 28 - 31 * (month / 4)
        cal.clear()
        cal.set(Calendar.ERA, GregorianCalendar.AD)
        cal.set(year, month - 1, day)
        cal.getTime()
        cal.add(Calendar.DATE, daysAfter)
        return cal.getTime()
    }
}
