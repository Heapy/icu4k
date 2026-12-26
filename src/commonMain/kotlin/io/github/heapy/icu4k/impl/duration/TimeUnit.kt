// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2008, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

/** Units are ordered from longest to shortest. Builders use ICU's historical approximations. */
class TimeUnit private constructor(
    private val name: String,
    internal val ordinal: Int,
    internal val duration: Long,
) {
    fun larger(): TimeUnit? = units.getOrNull(ordinal - 1)
    fun smaller(): TimeUnit? = units.getOrNull(ordinal + 1)
    fun ordinal(): Int = ordinal
    override fun toString(): String = name

    companion object {
        val YEAR = TimeUnit("year", 0, 31_557_600_000L)
        val MONTH = TimeUnit("month", 1, 2_630_880_000L)
        val WEEK = TimeUnit("week", 2, 604_800_000L)
        val DAY = TimeUnit("day", 3, 86_400_000L)
        val HOUR = TimeUnit("hour", 4, 3_600_000L)
        val MINUTE = TimeUnit("minute", 5, 60_000L)
        val SECOND = TimeUnit("second", 6, 1_000L)
        val MILLISECOND = TimeUnit("millisecond", 7, 1L)

        internal val units = listOf(YEAR, MONTH, WEEK, DAY, HOUR, MINUTE, SECOND, MILLISECOND)
    }
}

interface TimeUnitConstants {
    companion object {
        val YEAR = TimeUnit.YEAR
        val MONTH = TimeUnit.MONTH
        val WEEK = TimeUnit.WEEK
        val DAY = TimeUnit.DAY
        val HOUR = TimeUnit.HOUR
        val MINUTE = TimeUnit.MINUTE
        val SECOND = TimeUnit.SECOND
        val MILLISECOND = TimeUnit.MILLISECOND
    }
}
