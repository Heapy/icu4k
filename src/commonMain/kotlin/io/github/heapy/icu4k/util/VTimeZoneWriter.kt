// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.Grego
import kotlin.math.abs

internal class VTimeZoneWriter(private val output: Appendable) {
    private fun line(value: String) {
        output.append(value).append("\r\n")
    }

    fun replay(lines: List<String>, url: String?, modified: Date?) {
        for (original in lines) {
            when {
                original.startsWith("TZURL:") -> url?.let { line("TZURL:$it") }
                original.startsWith("LAST-MODIFIED:") -> modified?.let { line("LAST-MODIFIED:${date(it.getTime())}Z") }
                else -> line(original)
            }
        }
    }

    fun write(zone: BasicTimeZone, olsonId: String?, suffix: String, url: String?, modified: Date?) {
        line("BEGIN:VTIMEZONE")
        line("TZID:${zone.getID()}")
        url?.let { line("TZURL:$it") }
        modified?.let { line("LAST-MODIFIED:${date(it.getTime())}Z") }
        if (olsonId != null) line("X-TZINFO:$olsonId[${TimeZone.getTZDataVersion()}$suffix]")
        val standard = History(false)
        val daylight = History(true)
        var time = Long.MIN_VALUE
        while (standard.finalRule == null || daylight.finalRule == null) {
            val transition = zone.getNextTransition(time, false) ?: break
            check(transition.getTime() > time) { "Non-increasing time zone transitions" }
            time = transition.getTime()
            val history = if (transition.getTo()!!.getDSTSavings() == 0) standard else daylight
            history.add(transition)
        }
        if (time == Long.MIN_VALUE) {
            val offset = zone.getOffset(0L)
            val dst = offset != zone.getRawOffset()
            val name = zone.getID() + if (dst) "(DST)" else "(STD)"
            component(dst, name, offset, offset, -offset.toLong()) {}
        } else {
            daylight.finish()
            standard.finish()
        }
        line("END:VTIMEZONE")
    }

    // Group years separately for daylight and standard time, interleaving completed groups.
    private inner class History(private val daylight: Boolean) {
        var finalRule: AnnualTimeZoneRule? = null
        private var count = 0
        private var name = ""
        private var from = 0
        private var to = 0
        private var fromDst = 0
        private var year = 0
        private var month = 0
        private var dow = 0
        private var week = 0
        private var millis = 0
        private var start = 0L
        private var until = 0L

        fun add(t: TimeZoneTransition) {
            val target = t.getTo()!!
            val source = t.getFrom()!!
            if (finalRule == null && target is AnnualTimeZoneRule && target.getEndYear() == AnnualTimeZoneRule.MAX_YEAR) {
                finalRule = target
            }
            val before = source.getRawOffset() + source.getDSTSavings()
            val after = target.getRawOffset() + target.getDSTSavings()
            val fields = Grego.timeToFields(t.getTime() + before, null)
            val ordinal = Grego.getDayOfWeekInMonth(fields[0], fields[1], fields[2])
            if (count > 0) {
                if (fields[0] == year + count && target.getName() == name && before == from && after == to &&
                    fields[1] == month && fields[3] == dow && ordinal == week && fields[5] == millis
                ) {
                    until = t.getTime()
                    count++
                    return
                }
                emit()
            }
            name = target.getName()!!
            from = before
            fromDst = source.getDSTSavings()
            to = after
            year = fields[0]
            month = fields[1]
            dow = fields[3]
            week = ordinal
            millis = fields[5]
            start = t.getTime()
            until = start
            count = 1
        }

        private fun emit(forever: Boolean = false) {
            component(daylight, name, from, to, start) {
                if (count == 1) line("RDATE:${date(start + from)}")
                else byWeek(month, week, dow, if (forever) null else until + from)
            }
        }

        fun finish() {
            if (count == 0) return
            val rule = finalRule
            if (rule == null) return emit()
            if (count == 1) return annual(rule, start)
            if (matches(rule.getRule()!!)) return emit(forever = true)
            emit()
            val next = rule.getNextStart(until, from - fromDst, fromDst, false)
            if (next != null) annual(rule, next.getTime())
        }

        private fun matches(rule: DateTimeRule): Boolean {
            if (month != rule.getRuleMonth() || dow != rule.getRuleDayOfWeek() ||
                rule.getTimeRuleType() != DateTimeRule.WALL_TIME
            ) return false
            val day = rule.getRuleDayOfMonth()
            val rest = vtzMonthLengths[month] - day
            return when (rule.getDateRuleType()) {
                DateTimeRule.DOW -> rule.getRuleWeekInMonth() == week
                DateTimeRule.DOW_GEQ_DOM -> day % 7 == 1 && (day + 6) / 7 == week ||
                    month != 1 && rest % 7 == 6 && -(rest + 1) / 7 == week
                DateTimeRule.DOW_LEQ_DOM -> day % 7 == 0 && day / 7 == week ||
                    month != 1 && rest % 7 == 0 && -(rest / 7 + 1) == week
                else -> false
            }
        }

        private fun annual(rule: AnnualTimeZoneRule, time: Long) {
            val local = wallTime(rule.getRule()!!, from, fromDst)
            val clock = local.getRuleMillisInDay()
            val adjusted = time + clock.coerceIn(0, Grego.MILLIS_PER_DAY - 1) - clock
            val offset = rule.getRawOffset() + rule.getDSTSavings()
            component(daylight, rule.getName()!!, from, offset, adjusted) {
                val m = local.getRuleMonth()
                val day = local.getRuleDayOfMonth()
                val weekday = local.getRuleDayOfWeek()
                when (local.getDateRuleType()) {
                    DateTimeRule.DOM -> recurrence(m, "BYMONTHDAY=$day")
                    DateTimeRule.DOW -> byWeek(m, local.getRuleWeekInMonth(), weekday)
                    DateTimeRule.DOW_GEQ_DOM -> onOrAfter(m, day, weekday)
                    DateTimeRule.DOW_LEQ_DOM -> onOrBefore(m, day, weekday)
                }
            }
        }
    }

    private fun wallTime(rule: DateTimeRule, from: Int, fromDst: Int): DateTimeRule {
        if (rule.getTimeRuleType() == DateTimeRule.WALL_TIME) return rule
        var clock = rule.getRuleMillisInDay() + if (rule.getTimeRuleType() == DateTimeRule.UTC_TIME) from else fromDst
        val shift = when {
            clock < 0 -> -1
            clock >= Grego.MILLIS_PER_DAY -> 1
            else -> 0
        }
        var month = rule.getRuleMonth()
        var day = rule.getRuleDayOfMonth()
        var dow = rule.getRuleDayOfWeek()
        var type = rule.getDateRuleType()
        if (shift != 0) {
            clock -= shift * Grego.MILLIS_PER_DAY
            if (type == DateTimeRule.DOW) {
                val week = rule.getRuleWeekInMonth()
                if (week > 0) {
                    type = DateTimeRule.DOW_GEQ_DOM
                    day = 7 * (week - 1) + 1
                } else {
                    type = DateTimeRule.DOW_LEQ_DOM
                    day = vtzMonthLengths[month] + 7 * (week + 1)
                }
            }
            day += shift
            if (day == 0) {
                month = (month + 11) % 12
                day = vtzMonthLengths[month]
            } else if (day > vtzMonthLengths[month]) {
                month = (month + 1) % 12
                day = 1
            }
            if (type != DateTimeRule.DOM) dow = (dow + shift + 6) % 7 + 1
        }
        return if (type == DateTimeRule.DOM) DateTimeRule(month, day, clock, DateTimeRule.WALL_TIME)
        else DateTimeRule(month, day, dow, type == DateTimeRule.DOW_GEQ_DOM, clock, DateTimeRule.WALL_TIME)
    }

    private fun component(dst: Boolean, name: String, from: Int, to: Int, start: Long, body: () -> Unit) {
        val type = if (dst) "DAYLIGHT" else "STANDARD"
        line("BEGIN:$type")
        line("TZOFFSETTO:${offset(to)}")
        line("TZOFFSETFROM:${offset(from)}")
        line("TZNAME:$name")
        line("DTSTART:${date(start + from)}")
        body()
        line("END:$type")
    }

    private fun recurrence(month: Int, attributes: String) {
        line("RRULE:FREQ=YEARLY;BYMONTH=${month + 1};$attributes")
    }

    private fun byWeek(month: Int, week: Int, dow: Int, end: Long? = null) {
        val limit = if (end == null) "" else ";UNTIL=${date(end)}"
        recurrence(month, "BYDAY=$week${vtzWeekdays[dow - 1]}$limit")
    }

    private fun onOrBefore(month: Int, day: Int, dow: Int) {
        val rest = vtzMonthLengths[month] - day
        when {
            day % 7 == 0 -> byWeek(month, day / 7, dow)
            month != 1 && rest % 7 == 0 -> byWeek(month, -(rest / 7 + 1), dow)
            month == 1 && day == 29 -> byWeek(month, -1, dow)
            else -> onOrAfter(month, day - 6, dow)
        }
    }

    private fun onOrAfter(month: Int, day: Int, dow: Int) {
        val rest = vtzMonthLengths[month] - day
        if (day % 7 == 1) return byWeek(month, (day + 6) / 7, dow)
        if (month != 1 && rest % 7 == 6) return byWeek(month, -(rest + 1) / 7, dow)
        fun window(m: Int, start: Int, count: Int) {
            val first = if (start < 0 && m != 1) vtzMonthLengths[m] + start + 1 else start
            val days = (first until first + count).joinToString(",")
            recurrence(m, "BYDAY=${vtzWeekdays[dow - 1]};BYMONTHDAY=$days")
        }
        when {
            day <= 0 -> {
                val prev = 1 - day
                window((month + 11) % 12, -prev, prev)
                window(month, 1, 7 - prev)
            }
            rest < 6 -> {
                window((month + 1) % 12, 1, 6 - rest)
                window(month, day, rest + 1)
            }
            else -> window(month, day, 7)
        }
    }

    private fun digits(number: Int, width: Int = 2): String = number.toString().padStart(width, '0').takeLast(width)

    private fun clock(seconds: Int): String = digits(seconds / 3600) + digits(seconds / 60 % 60) + digits(seconds % 60)

    private fun offset(millis: Int): String = (if (millis < 0) "-" else "+") + clock(abs(millis / 1000))

    private fun date(time: Long): String {
        val fields = Grego.timeToFields(time, null)
        return digits(fields[0], 4) + digits(fields[1] + 1) + digits(fields[2]) + "T" + clock(fields[5] / 1000)
    }
}
