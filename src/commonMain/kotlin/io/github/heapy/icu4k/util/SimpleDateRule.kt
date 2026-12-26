// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

/** An annual month/day, optionally moved to an inclusive weekday before or after it. */
open class SimpleDateRule private constructor(
    private val month: Int,
    private val dayOfMonth: Int,
    private val dayOfWeek: Int,
    private val calendar: Calendar,
) : DateRule {
    constructor(month: Int, dayOfMonth: Int) : this(month, dayOfMonth, 0, GregorianCalendar())
    internal constructor(month: Int, dayOfMonth: Int, cal: Calendar) : this(month, dayOfMonth, 0, cal)
    constructor(month: Int, dayOfMonth: Int, dayOfWeek: Int, after: Boolean) :
        this(month, dayOfMonth, if (after) dayOfWeek else -dayOfWeek, GregorianCalendar())

    override fun firstAfter(start: Date): Date? = firstBetween(start, null)

    override fun firstBetween(start: Date, end: Date?): Date? {
        val c = calendar.clone()
        c.setTime(start)
        var year = c.get(Calendar.YEAR)
        val currentMonth = c.get(Calendar.MONTH)
        if (currentMonth > month) ++year
        var result = compute(year, c)
        if (currentMonth == month && result.before(start)) result = compute(year + 1, c)
        return result.takeUnless { end != null && it.after(end) }
    }

    override fun isOn(date: Date): Boolean {
        val c = calendar.clone()
        c.setTime(date)
        val day = c.get(Calendar.DAY_OF_YEAR)
        c.setTime(compute(c.get(Calendar.YEAR), c))
        return c.get(Calendar.DAY_OF_YEAR) == day
    }

    private fun compute(year: Int, c: Calendar): Date {
        c.clear()
        c.set(Calendar.ERA, c.getMaximum(Calendar.ERA))
        c.set(year, month, dayOfMonth)
        if (dayOfWeek != 0) {
            c.setTime(c.getTime())
            val weekday = c.get(Calendar.DAY_OF_WEEK)
            val delta = if (dayOfWeek > 0) (dayOfWeek - weekday + 7) % 7 else -((dayOfWeek + weekday + 7) % 7)
            c.add(Calendar.DATE, delta)
        }
        return c.getTime()
    }
}
