// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.Grego

internal val vtzWeekdays = listOf("SU", "MO", "TU", "WE", "TH", "FR", "SA")
internal val vtzMonthLengths = listOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

/** Read exactly one component, retaining unfolded properties for lossless re-emission. */
internal class VTimeZoneParser {
    private val lines = mutableListOf<String>()
    private val rules = mutableListOf<TimeZoneRule>()
    private var id: String? = null
    private var url: String? = null
    private var modified: Date? = null
    private var initialRaw = 0
    private var initialDst = 0
    private var first = Long.MAX_VALUE

    fun parse(source: Sequence<String>): VTimeZone? {
        for (physical in source) {
            val line = physical.replace("\r", "")
            if (lines.isEmpty()) {
                if (line == "BEGIN:VTIMEZONE") lines.add(line)
                continue
            }
            if (line == "END:VTIMEZONE") {
                lines.add(line)
                return try {
                    assemble()
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
            if (line.startsWith(' ') || line.startsWith('\t')) {
                lines[lines.lastIndex] += line.substring(1)
            } else if (line.isNotEmpty()) {
                lines.add(line)
            }
        }
        return null
    }

    private fun assemble(): VTimeZone? {
        var part: Observance? = null
        for (i in 1 until lines.lastIndex) {
            val line = lines[i]
            val sep = line.indexOf(':')
            if (sep < 0) continue
            val key = line.substring(0, sep)
            val value = line.substring(sep + 1)
            if (part == null) {
                when (key) {
                    "TZID" -> id = value
                    "TZURL" -> url = value
                    "LAST-MODIFIED" -> modified = Date(parseDate(value, 0))
                    "BEGIN" -> {
                        if (id == null || value != "STANDARD" && value != "DAYLIGHT") return null
                        part = Observance(value == "DAYLIGHT")
                    }
                }
            } else if (key == "END") {
                if (value != (if (part.dst) "DAYLIGHT" else "STANDARD")) return null
                addRule(part)
                part = null
            } else {
                part.set(key, value)
            }
        }
        if (part != null || rules.isEmpty()) return null
        val zoneId = id ?: return null
        normalizeFinalRules()
        val zone = RuleBasedTimeZone(zoneId, InitialTimeZoneRule("$zoneId(STD)", initialRaw, initialDst))
        rules.forEach(zone::addTransitionRule)
        return VTimeZone(zoneId, zone, lines, null, url, modified)
    }

    private class Observance(val dst: Boolean) {
        var start: String? = null
        var name: String? = null
        var from: String? = null
        var to: String? = null
        var annual: Boolean? = null
        val dates = mutableListOf<String>()

        fun set(key: String, value: String) {
            when (key) {
                "DTSTART" -> start = value
                "TZNAME" -> name = value
                "TZOFFSETFROM" -> from = value
                "TZOFFSETTO" -> to = value
                "RDATE" -> {
                    require(annual != true)
                    annual = false
                    value.split(',').filterTo(dates) { it.isNotEmpty() }
                }
                "RRULE" -> {
                    require(annual != false)
                    annual = true
                    dates.add(value)
                }
            }
        }
    }

    private fun addRule(part: Observance) {
        val from = parseOffset(requireNotNull(part.from))
        val to = parseOffset(requireNotNull(part.to))
        val start = parseDate(requireNotNull(part.start), from)
        val name = part.name ?: if (part.dst) "$id(DST)" else "$id(STD)"
        val dst = when {
            !part.dst -> 0
            to > from -> to - from
            else -> Grego.MILLIS_PER_HOUR
        }
        val raw = to - dst
        val rule = if (part.annual == true) {
            annualRule(name, raw, dst, start + from, part.dates)
        } else {
            val times = if (part.dates.isEmpty()) longArrayOf(start)
                else LongArray(part.dates.size) { parseDate(part.dates[it], from) }
            TimeArrayTimeZoneRule(name, raw, dst, times, DateTimeRule.UTC_TIME)
        }
        val earliest = requireNotNull(rule.getFirstStart(from, 0)).getTime()
        if (earliest < first) {
            first = earliest
            initialDst = if (dst == 0 && from - to == Grego.MILLIS_PER_HOUR) Grego.MILLIS_PER_HOUR else 0
            initialRaw = from - initialDst
        }
        rules.add(rule)
    }

    // A single unbounded recurrence stops affecting offsets after the last competing rule.
    private fun normalizeFinalRules() {
        val forever = rules.filterIsInstance<AnnualTimeZoneRule>().filter { it.getEndYear() == AnnualTimeZoneRule.MAX_YEAR }
        require(forever.size <= 2)
        val rule = forever.singleOrNull() ?: return
        if (rules.size == 1) {
            rules.clear()
            return
        }
        val raw = rule.getRawOffset()
        val dst = rule.getDSTSavings()
        val start = requireNotNull(rule.getFirstStart(initialRaw, initialDst))
        var last = start
        for (other in rules) {
            if (other === rule) continue
            val end = requireNotNull(other.getFinalStart(raw, dst))
            if (end > last) last = requireNotNull(rule.getNextStart(end.getTime(), other.getRawOffset(), other.getDSTSavings(), false))
        }
        rules[rules.indexOf(rule)] = if (last === start) {
            TimeArrayTimeZoneRule(rule.getName(), raw, dst, longArrayOf(start.getTime()), DateTimeRule.UTC_TIME)
        } else {
            AnnualTimeZoneRule(rule.getName(), raw, dst, rule.getRule(), rule.getStartYear(), Grego.timeToYear(last.getTime()))
        }
    }

    private class Recurrence {
        var month = -1
        var weekday = 0
        var ordinal = 0
        var days = listOf(0)
        var until = Long.MIN_VALUE

        fun positiveDays(): List<Int> = days.map { if (it > 0) it else vtzMonthLengths[month] + it + 1 }
    }

    private fun recurrence(text: String): Recurrence {
        val result = Recurrence()
        var yearly = false
        for (attr in text.split(';')) {
            if (attr.isEmpty()) continue
            require('=' in attr)
            val value = attr.substringAfter('=')
            when (attr.substringBefore('=')) {
                "FREQ" -> {
                    require(value == "YEARLY")
                    yearly = true
                }
                "UNTIL" -> result.until = parseDate(value, 0)
                "BYMONTH" -> {
                    require(value.length <= 2)
                    result.month = value.toInt() - 1
                    require(result.month in 0..11)
                }
                "BYDAY" -> {
                    require(value.length in 2..4)
                    result.weekday = vtzWeekdays.indexOf(value.takeLast(2)) + 1
                    require(result.weekday > 0)
                    if (value.length > 2) {
                        if (value.length == 4) require(value.first() in "+-")
                        result.ordinal = value.dropLast(2).toInt()
                        require(result.ordinal in -4..4 && result.ordinal != 0)
                    }
                }
                "BYMONTHDAY" -> {
                    result.days = value.split(',').filter { it.isNotEmpty() }.map { it.toInt() }
                    require(result.days.isNotEmpty())
                }
            }
        }
        require(yearly)
        return result
    }

    private fun annualRule(name: String, raw: Int, dst: Int, localStart: Long, dates: List<String>): AnnualTimeZoneRule {
        require(dates.size in 1..7)
        val recurrences = dates.map(::recurrence)
        val base = recurrences.first()
        val dow = base.weekday
        val nth = base.ordinal
        var month = base.month
        var day = base.days.first()
        if (recurrences.size == 1 && base.days.size > 1) {
            require(month >= 0 && dow != 0 && base.days.size == 7)
            val values = base.positiveDays().sorted()
            day = values.first()
            require(values.indices.all { values[it] == day + it })
        } else if (recurrences.size > 1) {
            // A seven-day window can straddle two adjacent months.
            require(month >= 0 && dow != 0 && recurrences.sumOf { it.days.size } == 7)
            require(recurrences.all { it.weekday == dow && it.month >= 0 && it.days.first() != 0 })
            val months = recurrences.map { it.month }.distinct()
            require(months.size <= 2)
            if (months.size == 2) {
                when (months.last() - month) {
                    -11, -1 -> month = months.last()
                    11, 1 -> Unit
                    else -> throw IllegalArgumentException("Non-adjacent months")
                }
            }
            day = recurrences.filter { it.month == month }.minOf { it.positiveDays().min() }
        }
        val fields = Grego.timeToFields(localStart, null)
        if (month < 0) month = fields[1]
        if (dow == 0 && nth == 0 && day == 0) day = fields[2]
        val millis = fields[5]
        val rule = when {
            dow == 0 && nth == 0 && day != 0 -> DateTimeRule(month, day, millis, DateTimeRule.WALL_TIME)
            dow != 0 && nth != 0 && day == 0 -> DateTimeRule(month, nth, dow, millis, DateTimeRule.WALL_TIME)
            dow != 0 && nth == 0 && day != 0 -> DateTimeRule(month, day, dow, true, millis, DateTimeRule.WALL_TIME)
            else -> throw IllegalArgumentException("Unsupported recurrence")
        }
        val until = recurrences.maxOf { it.until }
        val end = if (until == Long.MIN_VALUE) AnnualTimeZoneRule.MAX_YEAR else Grego.timeToYear(until)
        return AnnualTimeZoneRule(name, raw, dst, rule, fields[0], end)
    }

    private fun parseDate(text: String, offset: Int): Long {
        require((text.length == 15 || text.length == 16 && text.last() == 'Z') && text[8] == 'T')
        val year = text.substring(0, 4).toInt()
        val month = text.substring(4, 6).toInt() - 1
        val day = text.substring(6, 8).toInt()
        val hour = text.substring(9, 11).toInt()
        val minute = text.substring(11, 13).toInt()
        val second = text.substring(13, 15).toInt()
        require(year >= 0 && month in 0..11 && day in 1..Grego.monthLength(year, month))
        require(hour in 0..23 && minute in 0..59 && second in 0..59)
        return Grego.fieldsToDay(year, month, day) * Grego.MILLIS_PER_DAY +
            ((hour * 60 + minute) * 60 + second) * 1000 - if (text.length == 15) offset else 0
    }

    private fun parseOffset(text: String): Int {
        require(text.length == 5 || text.length == 7)
        require(text.first() in "+-")
        val min = text.substring(1, 3).toInt() * 60 + text.substring(3, 5).toInt()
        val sec = if (text.length == 7) text.substring(5).toInt() else 0
        return (min * 60 + sec) * if (text.first() == '-') -1000 else 1000
    }
}
