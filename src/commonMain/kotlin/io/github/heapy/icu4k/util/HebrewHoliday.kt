// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import kotlin.jvm.JvmField

open class HebrewHoliday : Holiday {
    constructor(month: Int, date: Int, name: String) : this(month, date, 1, name)

    // The ICU API accepts a length, but the rule represents the first day of the holiday.
    constructor(month: Int, date: Int, @Suppress("UNUSED_PARAMETER") length: Int, name: String) :
        super(name, SimpleDateRule(month, date, calendar))

    companion object {
        private val calendar = HebrewCalendar()
        @JvmField val ROSH_HASHANAH = HebrewHoliday(HebrewCalendar.TISHRI, 1, 2, "Rosh Hashanah")
        @JvmField val GEDALIAH = HebrewHoliday(HebrewCalendar.TISHRI, 3, "Fast of Gedaliah")
        @JvmField val YOM_KIPPUR = HebrewHoliday(HebrewCalendar.TISHRI, 10, "Yom Kippur")
        @JvmField val SUKKOT = HebrewHoliday(HebrewCalendar.TISHRI, 15, 6, "Sukkot")
        @JvmField val HOSHANAH_RABBAH = HebrewHoliday(HebrewCalendar.TISHRI, 21, "Hoshanah Rabbah")
        @JvmField val SHEMINI_ATZERET = HebrewHoliday(HebrewCalendar.TISHRI, 22, "Shemini Atzeret")
        @JvmField val SIMCHAT_TORAH = HebrewHoliday(HebrewCalendar.TISHRI, 23, "Simchat Torah")
        @JvmField val HANUKKAH = HebrewHoliday(HebrewCalendar.KISLEV, 25, "Hanukkah")
        @JvmField val TEVET_10 = HebrewHoliday(HebrewCalendar.TEVET, 10, "Fast of Tevet 10")
        @JvmField val TU_BSHEVAT = HebrewHoliday(HebrewCalendar.SHEVAT, 15, "Tu B'Shevat")
        @JvmField val ESTHER = HebrewHoliday(HebrewCalendar.ADAR, 13, "Fast of Esther")
        @JvmField val PURIM = HebrewHoliday(HebrewCalendar.ADAR, 14, "Purim")
        @JvmField val SHUSHAN_PURIM = HebrewHoliday(HebrewCalendar.ADAR, 15, "Shushan Purim")
        @JvmField val PASSOVER = HebrewHoliday(HebrewCalendar.NISAN, 15, 8, "Passover")
        @JvmField val YOM_HASHOAH = HebrewHoliday(HebrewCalendar.NISAN, 27, "Yom Hashoah")
        @JvmField val YOM_HAZIKARON = HebrewHoliday(HebrewCalendar.IYAR, 4, "Yom Hazikaron")
        @JvmField val YOM_HAATZMAUT = HebrewHoliday(HebrewCalendar.IYAR, 5, "Yom Ha'Atzmaut")
        @JvmField val PESACH_SHEINI = HebrewHoliday(HebrewCalendar.IYAR, 14, "Pesach Sheini")
        @JvmField val LAG_BOMER = HebrewHoliday(HebrewCalendar.IYAR, 18, "Lab B'Omer")
        @JvmField val YOM_YERUSHALAYIM = HebrewHoliday(HebrewCalendar.IYAR, 28, "Yom Yerushalayim")
        @JvmField val SHAVUOT = HebrewHoliday(HebrewCalendar.SIVAN, 6, 2, "Shavuot")
        @JvmField val TAMMUZ_17 = HebrewHoliday(HebrewCalendar.TAMUZ, 17, "Fast of Tammuz 17")
        @JvmField val TISHA_BAV = HebrewHoliday(HebrewCalendar.AV, 9, "Fast of Tisha B'Av")
        @JvmField val SELIHOT = HebrewHoliday(HebrewCalendar.ELUL, 21, "Selihot")
    }
}
