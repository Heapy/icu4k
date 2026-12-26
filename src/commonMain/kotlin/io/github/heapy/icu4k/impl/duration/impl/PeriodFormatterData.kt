// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2009-2011, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

import io.github.heapy.icu4k.impl.duration.TimeUnit
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.ECountVariant
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EDecimalHandling
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EFractionHandling
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EGender
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EHalfPlacement
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EHalfSupport
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.ENumberSystem
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EPluralization
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EUnitVariant
import io.github.heapy.icu4k.impl.duration.impl.DataRecord.EZeroHandling

/** Grammar for a single locale. Counts passed to this API are expressed in thousandths. */
class PeriodFormatterData(internal val localeName: String, private val dr: DataRecord) {
    fun pluralization(): Int = dr.pl
    fun allowZero(): Boolean = dr.allowZero
    fun weeksAloneOnly(): Boolean = dr.weeksAloneOnly
    fun useMilliseconds(): Int = dr.useMilliseconds

    fun appendPrefix(tl: Int, td: Int, sb: StringBuilder): Boolean {
        val scope = dr.scopeData?.get(tl * 3 + td) ?: return false
        sb.append(scope.prefix ?: return false)
        return scope.requiresDigitPrefix
    }

    fun appendSuffix(tl: Int, td: Int, sb: StringBuilder) {
        dr.scopeData?.get(tl * 3 + td)?.suffix?.let { sb.append(it) }
    }

    fun appendUnit(
        unit: TimeUnit, count: Int, cv: Int, uv: Int, useCountSep: Boolean, useDigitPrefix: Boolean,
        multiple: Boolean, last: Boolean, wasSkipped: Boolean, sb: StringBuilder,
    ): Boolean {
        val index = unit.ordinal()
        val skip = dr.requiresSkipMarker?.get(index) == true && dr.skippedUnitMarker != null
        if (skip && !wasSkipped && last) sb.append(dr.skippedUnitMarker)
        if (uv != EUnitVariant.PLURALIZED) {
            val medium = dr.mediumNames?.get(index)
            val short = dr.shortNames?.get(index)
            val name = if (uv == EUnitVariant.MEDIUM) medium ?: short else short ?: medium
            if (name != null) {
                appendCount(unit, false, false, count, cv, useCountSep, name, last, sb)
                return false
            }
        }

        val support = dr.halfSupport?.get(index)
        val useDecimal = cv == ECountVariant.HALF_FRACTION &&
            (support == EHalfSupport.NO || support == EHalfSupport.ONE_PLUS && count <= 1000)
        val amount = if (useDecimal) count / 500 * 500 else count
        val variant = if (useDecimal) ECountVariant.DECIMAL1 else cv
        var form = computeForm(unit, amount, variant, multiple && last)
        if (form == SINGULAR_SPELLED && dr.singularNames == null) form = SINGULAR
        var name = when (form) {
            SINGULAR_SPELLED -> dr.singularNames!![index]
            SINGULAR_NO_OMIT -> dr.pluralNames!![index][SINGULAR]
            HALF_SPELLED -> dr.halfNames!![index]
            else -> dr.pluralNames!![index][form]
        }
        if (name == null) {
            form = PLURAL
            name = dr.pluralNames!![index][form]
        }
        val omit = form == SINGULAR_SPELLED || form == HALF_SPELLED ||
            dr.omitSingularCount && form == SINGULAR || dr.omitDualCount && form == DUAL
        val suffix = appendCount(unit, omit, useDigitPrefix, amount, variant, useCountSep, name, last, sb)
        if (last && suffix >= 0) {
            (dr.rqdSuffixes?.getOrNull(suffix) ?: dr.optSuffixes?.getOrNull(suffix))?.let { sb.append(it) }
        }
        return skip
    }

    fun appendCount(
        unit: TimeUnit, omitCount: Boolean, useDigitPrefix: Boolean, count: Int, cv: Int,
        useSep: Boolean, name: String?, last: Boolean, sb: StringBuilder,
    ): Int {
        val halves = dr.halves
        val variant = if (cv == ECountVariant.HALF_FRACTION && halves == null) ECountVariant.INTEGER else cv
        if (!omitCount && useDigitPrefix) dr.digitPrefix?.let { sb.append(it) }
        var index = unit.ordinal()
        var label = name
        when (variant) {
            ECountVariant.INTEGER -> if (!omitCount) appendInteger(count / 1000, 1, 10, sb)
            ECountVariant.INTEGER_CUSTOM -> {
                var value = count / 1000
                if (unit == TimeUnit.MINUTE && value != 0 && value % 5 == 0) {
                    if (dr.fifteenMinutes != null && (value == 15 || value == 45)) {
                        value /= 15
                        label = dr.fifteenMinutes
                        index = 8
                    } else if (dr.fiveMinutes != null) {
                        value /= 5
                        label = dr.fiveMinutes
                        index = 9
                    }
                }
                if (!omitCount) appendInteger(value, 1, 10, sb)
            }
            ECountVariant.HALF_FRACTION -> {
                val parts = count / 500
                if (parts != 1 && !omitCount) appendCountValue(count, 1, 0, sb)
                if (parts and 1 != 0) {
                    if (parts == 1 && dr.halfNames?.get(index) != null) {
                        sb.append(label)
                        return if (last) index else -1
                    }
                    var solo = if (parts == 1) 0 else 1
                    if (halves!!.size > 2 && dr.genders?.get(index) == EGender.F) solo += 2
                    val placement = dr.halfPlacements?.get(solo and 1) ?: EHalfPlacement.PREFIX
                    val half = halves[solo]
                    val measure = dr.measures?.get(index)
                    when (placement) {
                        EHalfPlacement.PREFIX -> sb.append(half)
                        EHalfPlacement.AFTER_FIRST -> {
                            if (measure == null) {
                                sb.append(label).append(half)
                                return if (last) index else -1
                            }
                            sb.append(measure).append(half)
                            if (useSep && !omitCount) sb.append(dr.countSep)
                            sb.append(label)
                            return -1
                        }
                        EHalfPlacement.LAST -> {
                            if (measure != null) sb.append(measure)
                            if (useSep && !omitCount) sb.append(dr.countSep)
                            sb.append(label).append(half)
                            return if (last) index else -1
                        }
                    }
                }
            }
            else -> {
                val decimals = when (variant) {
                    ECountVariant.DECIMAL2 -> 2
                    ECountVariant.DECIMAL3 -> 3
                    else -> 1
                }
                if (!omitCount) appendCountValue(count, 1, decimals, sb)
            }
        }
        if (!omitCount) {
            if (useSep) sb.append(dr.countSep)
            dr.measures?.getOrNull(index)?.let { sb.append(it) }
        }
        sb.append(label)
        return if (last) index else -1
    }

    fun appendCountValue(count: Int, integralDigits: Int, decimalDigits: Int, sb: StringBuilder) {
        if (decimalDigits == 0) return appendInteger(count / 1000, integralDigits, 10, sb)
        if (dr.requiresDigitSeparator && sb.isNotEmpty()) sb.append(' ')
        appendDigits(count / 1000L, integralDigits, 10, sb)
        val fraction = count % 1000 / when (decimalDigits) {
            1 -> 100
            2 -> 10
            else -> 1
        }
        sb.append(dr.decimalSep)
        appendDigits(fraction.toLong(), decimalDigits, decimalDigits, sb)
        if (dr.requiresDigitSeparator) sb.append(' ')
    }

    fun appendInteger(num: Int, mindigits: Int, maxdigits: Int, sb: StringBuilder) {
        dr.numberNames?.getOrNull(num)?.let {
            sb.append(it)
            return
        }
        if (dr.requiresDigitSeparator && sb.isNotEmpty()) sb.append(' ')
        when (dr.numberSystem) {
            ENumberSystem.DEFAULT -> appendDigits(num.toLong(), mindigits, maxdigits, sb)
            ENumberSystem.CHINESE_TRADITIONAL -> sb.append(Utils.chineseNumber(num.toLong(), Utils.ChineseDigits.TRADITIONAL))
            ENumberSystem.CHINESE_SIMPLIFIED -> sb.append(Utils.chineseNumber(num.toLong(), Utils.ChineseDigits.SIMPLIFIED))
            ENumberSystem.KOREAN -> sb.append(Utils.chineseNumber(num.toLong(), Utils.ChineseDigits.KOREAN))
        }
        if (dr.requiresDigitSeparator) sb.append(' ')
    }

    fun appendDigits(num: Long, mindigits: Int, maxdigits: Int, sb: StringBuilder) {
        val digits = CharArray(maxdigits)
        var pos = maxdigits
        var n = num
        while (pos > 0 && n > 0) {
            digits[--pos] = dr.zero + (n % 10).toInt()
            n /= 10
        }
        while (pos > maxdigits - mindigits) digits[--pos] = dr.zero
        sb.appendRange(digits, pos, maxdigits)
    }

    fun appendSkippedUnit(sb: StringBuilder) {
        dr.skippedUnitMarker?.let { sb.append(it) }
    }

    fun appendUnitSeparator(
        @Suppress("UNUSED_PARAMETER") unit: TimeUnit, longSep: Boolean, afterFirst: Boolean,
        beforeLast: Boolean, sb: StringBuilder,
    ): Boolean {
        val separators = dr.unitSep
        if (longSep && separators != null) {
            val index = (if (afterFirst) 2 else 0) + (if (beforeLast) 1 else 0)
            sb.append(separators[index])
            return dr.unitSepRequiresDP?.get(index) == true
        }
        dr.shortUnitSep?.let { sb.append(it) }
        return false
    }

    private fun computeForm(unit: TimeUnit, count: Int, cv: Int, lastOfMultiple: Boolean): Int {
        if (dr.pl == EPluralization.NONE) return PLURAL
        val value = count / 1000
        when (cv) {
            ECountVariant.INTEGER, ECountVariant.INTEGER_CUSTOM -> Unit
            ECountVariant.HALF_FRACTION -> {
                val parts = count / 500
                when (dr.fractionHandling) {
                    EFractionHandling.FPLURAL -> return PLURAL
                    EFractionHandling.FSINGULAR_PLURAL_ANDAHALF, EFractionHandling.FSINGULAR_PLURAL -> {
                        if (parts == 1) return if (dr.halfNames?.get(unit.ordinal()) != null) HALF_SPELLED else SINGULAR_NO_OMIT
                        if (parts and 1 != 0 && dr.pl == EPluralization.ARABIC && parts > 21) return SINGULAR_NO_OMIT
                        if (parts == 3 && dr.pl == EPluralization.PLURAL &&
                            dr.fractionHandling != EFractionHandling.FSINGULAR_PLURAL_ANDAHALF
                        ) return PLURAL
                    }
                    EFractionHandling.FPAUCAL -> if (parts == 1 || parts == 3) return PAUCAL
                    else -> throw IllegalStateException()
                }
            }
            else -> return when (dr.decimalHandling) {
                EDecimalHandling.DSINGULAR -> SINGULAR_NO_OMIT
                EDecimalHandling.DSINGULAR_SUBONE -> if (count < 1000) SINGULAR_NO_OMIT else PLURAL
                EDecimalHandling.DPAUCAL -> if (dr.pl == EPluralization.PAUCAL) PAUCAL else PLURAL
                else -> PLURAL
            }
        }
        if (count == 0 && dr.zeroHandling == EZeroHandling.ZSINGULAR) return SINGULAR_SPELLED
        return when (dr.pl) {
            EPluralization.PLURAL -> if (value == 1) SINGULAR_SPELLED else PLURAL
            EPluralization.DUAL -> when (value) {
                1 -> SINGULAR
                2 -> DUAL
                else -> PLURAL
            }
            EPluralization.PAUCAL -> {
                val rem = value % 100
                when (if (rem > 20) rem % 10 else rem) {
                    1 -> SINGULAR
                    in 2..4 -> PAUCAL
                    else -> PLURAL
                }
            }
            EPluralization.HEBREW -> when {
                value == 2 -> DUAL
                value == 1 -> if (lastOfMultiple) SINGULAR_SPELLED else SINGULAR
                unit == TimeUnit.YEAR && value > 11 -> SINGULAR_NO_OMIT
                else -> PLURAL
            }
            EPluralization.ARABIC -> when {
                value == 2 -> DUAL
                value == 1 -> SINGULAR
                value > 10 -> SINGULAR_NO_OMIT
                else -> PLURAL
            }
            else -> throw IllegalStateException()
        }
    }

    private companion object {
        const val PLURAL = 0
        const val SINGULAR = 1
        const val DUAL = 2
        const val PAUCAL = 3
        const val SINGULAR_SPELLED = 4
        const val SINGULAR_NO_OMIT = 5
        const val HALF_SPELLED = 6
    }
}
