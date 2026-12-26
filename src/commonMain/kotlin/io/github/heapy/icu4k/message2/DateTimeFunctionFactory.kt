// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.text.DateFormat
import io.github.heapy.icu4k.text.dateFormatCalendarInput
import io.github.heapy.icu4k.util.Calendar
import io.github.heapy.icu4k.util.GregorianCalendar
import io.github.heapy.icu4k.util.SimpleTimeZone
import io.github.heapy.icu4k.util.TimeZone
import io.github.heapy.icu4k.util.ULocale

internal class DateTimeFunctionFactory(private val kind: String) : FunctionFactory {
    override fun create(locale: ULocale, fixedOptions: Map<String, Any?>): Function {
        var effective = OptUtils.locale(fixedOptions, locale)
        val skeleton = when (kind) {
            "date" -> date(fixedOptions, "fields", "length")
            "time" -> time(fixedOptions, "precision")
            else -> date(fixedOptions, "dateFields", "dateLength") + time(fixedOptions, "timePrecision")
        }.ifEmpty {
            OptUtils.string(fixedOptions, "icu:skeleton").orEmpty()
        }.ifEmpty {
            when (kind) {
                "date" -> "yMMMdE"
                "time" -> "jm"
                else -> "yMMMdEjm"
            }
        }
        val zoneId = OptUtils.string(fixedOptions, "timeZone")
        val zone = if (zoneId.isNullOrEmpty()) TimeZone.getDefault() else TimeZone.getTimeZone(zoneId)
        val calendar = OptUtils.string(fixedOptions, "calendar")
        if (!calendar.isNullOrEmpty()) {
            effective = ULocale.Builder().setLocale(effective).setUnicodeLocaleKeyword("ca", calendar).build()
        }
        val fmt = DateFormat.getInstanceForSkeleton(skeleton, effective)
        if (zone != TimeZone.UNKNOWN_ZONE) fmt.setTimeZone(zone)
        return DateFunction(fmt, OptUtils.reportErrors(fixedOptions))
    }

    private fun date(options: Map<String, Any?>, fields: String, length: String): String {
        val style = when (OptUtils.string(options, length)) {
            "long" -> 0
            "medium" -> 1
            "short" -> 2
            else -> return ""
        }
        val weekday = weekdays[style]
        val month = months[style]
        return when (OptUtils.string(options, fields)) {
            "weekday" -> weekday
            "day-weekday" -> "d" + weekday
            "month-day" -> month + "d"
            "month-day-weekday" -> month + "d" + weekday
            "year-month-day" -> "y" + month + "d"
            "year-month-day-weekday" -> "y" + month + "d" + weekday
            else -> ""
        }
    }

    private fun time(options: Map<String, Any?>, precision: String): String {
        val hour = when (OptUtils.string(options, "hour12").orEmpty()) {
            "" -> "j"
            "true" -> "h"
            "false" -> "H"
            else -> ""
        }
        val clock = if (hour.isEmpty()) "" else when (OptUtils.string(options, precision)) {
            "hour" -> hour
            "minute" -> hour + "m"
            "second" -> hour + "ms"
            else -> ""
        }
        return clock + when (OptUtils.string(options, "timeZoneStyle")) {
            "long" -> "zzzz"
            "short" -> "z"
            else -> ""
        }
    }

    private class DateFunction(private val formatter: DateFormat, private val strict: Boolean) : Function {
        override fun format(toFormat: Any?, variableOptions: Map<String, Any?>): FormattedPlaceholder? {
            if (toFormat == null) return null
            val value = if (toFormat is CharSequence) {
                val parsed = parseIso(toFormat.toString())
                if (parsed == null) {
                    if (strict) throw IllegalArgumentException("bad-operand: argument must be ISO 8601")
                    return FormattedPlaceholder(toFormat.toString(), PlainStringFormattedValue("{|$toFormat|}"))
                }
                parsed
            } else dateFormatCalendarInput(toFormat) ?: toFormat
            return FormattedPlaceholder(value, PlainStringFormattedValue(formatter.format(value)))
        }
    }

    private companion object {
        val weekdays = listOf("EEEE", "E", "EEEEEE")
        val months = listOf("MMMM", "MMM", "M")
        val iso = Regex(
            """^([0-9]{4})-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])""" +
                """(?:T([01][0-9]|2[0-3]):([0-5][0-9]):([0-5][0-9])(?:\.([0-9]{1,3}))?""" +
                """(Z|[+-](?:(?:0[0-9]|1[0-3]):[0-5][0-9]|14:00))?)?$"""
        )

        fun parseIso(text: String): Calendar? {
            val fields = iso.matchEntire(text)?.groupValues ?: return null
            fun number(i: Int) = fields[i].toIntOrNull() ?: 0
            val result = GregorianCalendar(number(1), number(2) - 1, number(3), number(4), number(5), number(6))
            result.set(Calendar.MILLISECOND, fields[7].padEnd(3, '0').toInt())
            val zone = fields[8]
            if (zone == "Z") {
                result.setTimeZone(TimeZone.GMT_ZONE)
            } else if (zone.isNotEmpty()) {
                val sign = if (zone[0] == '-') -1 else 1
                val minutes = zone.substring(1, 3).toInt() * 60 + zone.substring(4).toInt()
                result.setTimeZone(SimpleTimeZone(sign * minutes * 60_000, "offset"))
            }
            return result
        }
    }
}
