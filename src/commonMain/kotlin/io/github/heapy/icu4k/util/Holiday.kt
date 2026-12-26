// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2011, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.data.HolidayBundle
import kotlin.concurrent.Volatile
import kotlin.jvm.JvmStatic

/** Named calendar rule. The tables describe the historical ICU data, not current legal holidays. */
abstract class Holiday protected constructor(private val name: String, @Volatile private var rule: DateRule) : DateRule {
    override fun firstAfter(start: Date): Date? = rule.firstAfter(start)
    override fun firstBetween(start: Date, end: Date?): Date? = rule.firstBetween(start, end)
    override fun isOn(date: Date): Boolean = rule.isOn(date)
    override fun isBetween(start: Date, end: Date?): Boolean = rule.isBetween(start, end)
    open fun getRule(): DateRule = rule
    open fun setRule(rule: DateRule) { this.rule = rule }

    open fun getDisplayName(): String = getDisplayName(ULocale.getDefault(ULocale.Category.DISPLAY))
    open fun getDisplayName(locale: ULocale): String = try {
        HolidayBundle.forLocale(locale).getString(name)
    } catch (_: MissingResourceException) {
        name
    }

    companion object {
        @JvmStatic fun getHolidays(): Array<Holiday> = getHolidays(ULocale.getDefault(ULocale.Category.FORMAT))

        @Suppress("UNCHECKED_CAST")
        @JvmStatic fun getHolidays(locale: ULocale): Array<Holiday> = try {
            HolidayBundle.forLocale(locale).getObject("holidays") as Array<Holiday>
        } catch (_: MissingResourceException) {
            emptyArray()
        }
    }
}
