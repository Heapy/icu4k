// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2004-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.math.BigDecimal

/** Convert epoch-based times to and from 100 ns ticks since 0001-01-01. */
object UniversalTimeScale {
    const val JAVA_TIME = 0
    const val UNIX_TIME = 1
    const val ICU4C_TIME = 2
    const val WINDOWS_FILE_TIME = 3
    const val DOTNET_DATE_TIME = 4
    const val MAC_OLD_TIME = 5
    const val MAC_TIME = 6
    const val EXCEL_TIME = 7
    const val DB2_TIME = 8
    const val UNIX_MICROSECONDS_TIME = 9
    @Deprecated("The number of supported scales can change")
    const val MAX_SCALE = 10

    const val UNITS_VALUE = 0
    const val EPOCH_OFFSET_VALUE = 1
    const val FROM_MIN_VALUE = 2
    const val FROM_MAX_VALUE = 3
    const val TO_MIN_VALUE = 4
    const val TO_MAX_VALUE = 5
    const val EPOCH_OFFSET_PLUS_1_VALUE = 6
    @Deprecated("Internal rounding parameter")
    const val EPOCH_OFFSET_MINUS_1_VALUE = 7
    @Deprecated("Internal rounding parameter")
    const val UNITS_ROUND_VALUE = 8
    @Deprecated("Internal rounding parameter")
    const val MIN_ROUND_VALUE = 9
    @Deprecated("Internal rounding parameter")
    const val MAX_ROUND_VALUE = 10
    @Deprecated("The number of scale parameters can change")
    const val MAX_SCALE_VALUE = 11

    private const val SECOND = 10_000_000L
    private const val DAY = 86_400L * SECOND
    private const val UNIX_EPOCH = 621_355_968_000_000_000L

    private class Scale(
        val units: Long, epochTicks: Long, val fromMin: Long, val fromMax: Long,
        val toMin: Long = Long.MIN_VALUE, val toMax: Long = Long.MAX_VALUE,
    ) {
        val epoch = epochTicks / units
        val half = units / 2
        val minRound = Long.MIN_VALUE + half
        val maxRound = Long.MAX_VALUE - half
        val plus = if (units == 1L) epoch else epoch + 1
        val minus = if (units == 1L) epoch else epoch - 1

        fun from(value: BigDecimal): BigDecimal = value.add(BigDecimal(epoch)).multiply(BigDecimal(units))
        fun to(value: BigDecimal, rounding: Int): BigDecimal =
            value.divide(BigDecimal(units), rounding).subtract(BigDecimal(epoch))
    }

    private val milliseconds = Scale(
        10_000, UNIX_EPOCH, -984_472_800_485_477, 860_201_606_885_477,
        -9_223_372_036_854_774_999, 9_223_372_036_854_774_999,
    )
    private val days = Scale(DAY, 599_265_216_000_000_000, -11_368_793, 9_981_605)
    private val scales = arrayOf(
        milliseconds,
        Scale(SECOND, UNIX_EPOCH, -984_472_800_485, 860_201_606_885),
        milliseconds,
        Scale(1, 504_911_232_000_000_000, Long.MIN_VALUE, 8_718_460_804_854_775_807, -8_718_460_804_854_775_808),
        Scale(1, 0, Long.MIN_VALUE, Long.MAX_VALUE),
        Scale(SECOND, 600_527_520_000_000_000, -982_389_955_685, 862_284_451_685),
        Scale(SECOND, 631_139_040_000_000_000, -985_451_107_685, 859_223_299_685),
        days,
        days,
        Scale(
            10, UNIX_EPOCH, -984_472_800_485_477_580, 860_201_606_885_477_580,
            -9_223_372_036_854_775_804, 9_223_372_036_854_775_804,
        ),
    )

    private fun data(scale: Int): Scale = scales.getOrNull(scale)
        ?: throw IllegalArgumentException("scale out of range: $scale")

    fun from(otherTime: Long, timeScale: Int): Long {
        val s = data(timeScale)
        require(otherTime in s.fromMin..s.fromMax) { "otherTime out of range:$otherTime" }
        return (otherTime + s.epoch) * s.units
    }

    fun bigDecimalFrom(otherTime: Double, timeScale: Int): BigDecimal =
        data(timeScale).from(BigDecimal.valueOf(otherTime))

    fun bigDecimalFrom(otherTime: Long, timeScale: Int): BigDecimal = data(timeScale).from(BigDecimal(otherTime))

    fun bigDecimalFrom(otherTime: BigDecimal, timeScale: Int): BigDecimal = data(timeScale).from(otherTime)

    /** Round half away from zero in ticks before subtracting the destination epoch. */
    fun toLong(universalTime: Long, timeScale: Int): Long {
        val s = data(timeScale)
        require(universalTime in s.toMin..s.toMax) { "universalTime out of range:$universalTime" }
        // Near a Long boundary, round in the opposite direction and compensate by one whole unit.
        return when {
            universalTime < s.minRound -> (universalTime + s.half) / s.units - s.plus
            universalTime < 0 -> (universalTime - s.half) / s.units - s.epoch
            universalTime > s.maxRound -> (universalTime - s.half) / s.units - s.minus
            else -> (universalTime + s.half) / s.units - s.epoch
        }
    }

    fun toBigDecimal(universalTime: Long, timeScale: Int): BigDecimal =
        data(timeScale).to(BigDecimal(universalTime), BigDecimal.ROUND_HALF_UP)

    fun toBigDecimal(universalTime: BigDecimal, timeScale: Int): BigDecimal =
        data(timeScale).to(universalTime, BigDecimal.ROUND_HALF_UP)

    @Deprecated("Internal ICU conversion with truncation")
    fun toBigDecimalTrunc(universalTime: BigDecimal, timeScale: Int): BigDecimal =
        data(timeScale).to(universalTime, BigDecimal.ROUND_DOWN)

    @Suppress("DEPRECATION")
    fun getTimeScaleValue(scale: Int, value: Int): Long {
        val s = data(scale)
        return when (value) {
            UNITS_VALUE -> s.units
            EPOCH_OFFSET_VALUE -> s.epoch
            FROM_MIN_VALUE -> s.fromMin
            FROM_MAX_VALUE -> s.fromMax
            TO_MIN_VALUE -> s.toMin
            TO_MAX_VALUE -> s.toMax
            EPOCH_OFFSET_PLUS_1_VALUE -> s.plus
            EPOCH_OFFSET_MINUS_1_VALUE -> s.minus
            UNITS_ROUND_VALUE -> s.half
            MIN_ROUND_VALUE -> s.minRound
            MAX_ROUND_VALUE -> s.maxRound
            else -> throw IllegalArgumentException("value out of range: $value")
        }
    }
}
