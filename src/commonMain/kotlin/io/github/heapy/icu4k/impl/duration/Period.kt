// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2008, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration

import io.github.heapy.icu4k.impl.duration.impl.DataRecord.ETimeLimit

/** Each stored count is one plus the number of thousandths. Zero means the unit was omitted. */
class Period private constructor(
    internal val timeLimit: Int,
    internal val inFuture: Boolean,
    private val counts: IntArray,
) {
    fun and(count: Float, unit: TimeUnit): Period = update(unit, encoded(count))
    fun omit(unit: TimeUnit): Period = update(unit, 0)
    fun at(): Period = withLimit(ETimeLimit.NOLIMIT)
    fun moreThan(): Period = withLimit(ETimeLimit.MT)
    fun lessThan(): Period = withLimit(ETimeLimit.LT)
    fun inFuture(): Period = inFuture(true)
    fun inPast(): Period = inFuture(false)
    fun inFuture(future: Boolean): Period = if (future == inFuture) this else Period(timeLimit, future, counts)
    fun inPast(past: Boolean): Period = inFuture(!past)
    fun isSet(): Boolean = counts.any { it != 0 }
    fun isSet(unit: TimeUnit): Boolean = counts[unit.ordinal] > 0
    fun getCount(unit: TimeUnit): Float = counts[unit.ordinal].let { if (it == 0) 0f else (it - 1) / 1000f }
    fun isInFuture(): Boolean = inFuture
    fun isInPast(): Boolean = !inFuture
    fun isMoreThan(): Boolean = timeLimit == ETimeLimit.MT
    fun isLessThan(): Boolean = timeLimit == ETimeLimit.LT
    internal fun copyCounts(): IntArray = counts.copyOf()

    private fun update(unit: TimeUnit, value: Int): Period {
        if (counts[unit.ordinal] == value) return this
        return Period(timeLimit, inFuture, counts.copyOf().also { it[unit.ordinal] = value })
    }

    private fun withLimit(limit: Int): Period = if (timeLimit == limit) this else Period(limit, inFuture, counts)

    override fun equals(other: Any?): Boolean = this === other || other is Period && timeLimit == other.timeLimit &&
        inFuture == other.inFuture && counts.contentEquals(other.counts)

    override fun hashCode(): Int {
        var hash = (timeLimit shl 1) or if (inFuture) 1 else 0
        for (value in counts) hash = (hash shl 2) xor value
        return hash
    }

    companion object {
        fun at(count: Float, unit: TimeUnit): Period = create(ETimeLimit.NOLIMIT, count, unit)
        fun moreThan(count: Float, unit: TimeUnit): Period = create(ETimeLimit.MT, count, unit)
        fun lessThan(count: Float, unit: TimeUnit): Period = create(ETimeLimit.LT, count, unit)

        private fun create(limit: Int, count: Float, unit: TimeUnit): Period =
            Period(limit, false, IntArray(TimeUnit.units.size).also { it[unit.ordinal] = encoded(count) })

        private fun encoded(count: Float): Int {
            require(!(count < 0f)) { "count ($count) cannot be negative" }
            return (count * 1000).toInt() + 1
        }
    }
}
