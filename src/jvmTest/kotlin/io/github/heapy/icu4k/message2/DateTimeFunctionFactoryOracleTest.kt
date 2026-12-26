// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.message2

import com.ibm.icu.message2.FunctionFactory as JFactory
import io.github.heapy.icu4k.util.ULocale
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.Date
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class DateTimeFunctionFactoryOracleTest {
    @Test
    fun dateTimeSkeletonsAndHostTypes() {
        val ctor = Class.forName("com.ibm.icu.message2.DateTimeFunctionFactory")
            .getDeclaredConstructor(String::class.java).apply { isAccessible = true }
        val cases = listOf(
            "date" to emptyMap(), "time" to emptyMap(), "datetime" to emptyMap(),
            "time" to mapOf("precision" to "second", "hour12" to "false", "timeZoneStyle" to "long"),
            "date" to mapOf("fields" to "year-month-day", "length" to "long", "calendar" to "buddhist"),
            "datetime" to mapOf("dateFields" to "month-day-weekday", "dateLength" to "short", "timePrecision" to "hour"),
            "datetime" to mapOf("icu:skeleton" to "yMMMMdHmsSSS", "u:locale" to "fr_CA"),
        )
        for (id in listOf("en", "ja", "de", "ar", "fr", "th")) for ((kind, options) in cases) {
            val opts = options + ("timeZone" to "America/Los_Angeles")
            val j = (ctor.newInstance(kind) as JFactory).create(Locale.forLanguageTag(id), opts)
            val k = DateTimeFunctionFactory(kind).create(ULocale(id), opts)
            for (input in listOf(
                "2024-02-29", "1999-12-31T23:59:59.888Z", "2025-01-02T03:04:05.7+05:30",
                "2000-02-29T13:14:15.7+02:30", "bad", Date(0), LocalDate.of(2020, 3, 10),
                OffsetDateTime.parse("2021-06-11T12:23:34-04:00"), 0L,
            )) {
                assertEquals(j.formatToString(input, emptyMap()), k.formatToString(input, emptyMap()), "$id $kind $opts $input")
            }
        }
    }
}
