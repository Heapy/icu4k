// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2010, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

/** Selects a rule by effective date. A null rule disables events until the next transition. */
open class RangeDateRule : DateRule {
    private class Range(val start: Date, val rule: DateRule?)
    private val ranges = mutableListOf<Range>()

    open fun add(rule: DateRule?) = add(Date(Long.MIN_VALUE), rule)

    open fun add(start: Date, rule: DateRule?) {
        val index = upperBound(start)
        val range = Range(Date(start.getTime()), rule)
        if (index > 0 && ranges[index - 1].start == start) ranges[index - 1] = range
        else ranges.add(index, range)
    }

    private fun upperBound(date: Date): Int {
        var low = 0
        var high = ranges.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (ranges[mid].start.after(date)) high = mid else low = mid + 1
        }
        return low
    }

    override fun firstAfter(start: Date): Date? = firstBetween(start, null)

    override fun firstBetween(start: Date, end: Date?): Date? {
        // ICU4J 78.3 can repeatedly visit the same second range. Advance once per transition.
        for (i in maxOf(0, upperBound(start) - 1) until ranges.size) {
            val range = ranges[i]
            val lower = if (start.before(range.start)) range.start else start
            if (end != null && !lower.before(end)) break
            val rule = range.rule ?: continue
            val next = ranges.getOrNull(i + 1)?.start
            val limit = if (end == null || next != null && next.before(end)) next else end
            val candidate = if (limit == null) rule.firstAfter(lower) else rule.firstBetween(lower, limit)
            if (candidate != null && !candidate.before(lower) && (limit == null || candidate.before(limit))) {
                return candidate
            }
        }
        return null
    }

    override fun isOn(date: Date): Boolean = ranges.getOrNull(upperBound(date) - 1)?.rule?.isOn(date) == true
}
