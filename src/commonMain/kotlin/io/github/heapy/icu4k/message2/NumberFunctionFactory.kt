// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.math.BigDecimal
import io.github.heapy.icu4k.message2.MFDataModel.CatchallKey
import io.github.heapy.icu4k.number.GroupingStrategy
import io.github.heapy.icu4k.number.LocalizedNumberFormatter
import io.github.heapy.icu4k.number.Notation
import io.github.heapy.icu4k.number.NumberFormatter
import io.github.heapy.icu4k.number.Precision
import io.github.heapy.icu4k.number.SignDisplay
import io.github.heapy.icu4k.number.UnitWidth
import io.github.heapy.icu4k.text.NumberingSystem
import io.github.heapy.icu4k.text.PluralRules
import io.github.heapy.icu4k.util.Currency
import io.github.heapy.icu4k.util.CurrencyAmount
import io.github.heapy.icu4k.util.NoUnit
import io.github.heapy.icu4k.util.ULocale
import kotlin.math.floor

internal class NumberFunctionFactory(private val kind: String) : FunctionFactory {
    override fun create(locale: ULocale, fixedOptions: Map<String, Any?>): Function {
        val select = OptUtils.string(fixedOptions, "select").orEmpty()
        val type = when (select) {
            "exact" -> null
            "ordinal" -> PluralRules.PluralType.ORDINAL
            "", "cardinal" -> PluralRules.PluralType.CARDINAL
            else -> {
                if (OptUtils.reportErrors(fixedOptions)) {
                    throw IllegalArgumentException("bad-option: invalid value `$select` for `select`.")
                }
                PluralRules.PluralType.CARDINAL
            }
        }
        val rules = type?.let { PluralRules.forLocale(locale, it) }
        return NumberFunction(OptUtils.locale(fixedOptions, locale), rules, fixedOptions.toMap())
    }

    private inner class NumberFunction(
        private val locale: ULocale,
        private val rules: PluralRules?,
        private val fixed: Map<String, Any?>,
    ) : Function {
        private val formatter = formatter(locale, fixed)

        override fun format(toFormat: Any?, variableOptions: Map<String, Any?>): FormattedPlaceholder {
            val options = if (variableOptions.isEmpty()) fixed else fixed + variableOptions
            val fmt = if (options === fixed) formatter else formatter(locale, options)
            var input: Any? = toFormat ?: throw NullPointerException(NULL_ARGUMENT)
            val result = if (input is CurrencyAmount) {
                fmt.format(input)
            } else {
                if (kind == "integer") {
                    if (input is CharSequence) input = OptUtils.asNumber(input)
                    if (input is Number) input = input.toLong()
                }
                val value = adjusted(input, options)
                if (value == null) PlainStringFormattedValue("{|$input|}") else fmt.format(value)
            }
            return FormattedPlaceholder(input, result, OptUtils.direction(variableOptions, locale), false)
        }

        override fun matches(value: Any?, keys: List<String>, variableOptions: Map<String, Any?>): List<String>? {
            if (kind == "currency") return null
            if (value == null) return emptyList()
            val raw = if (value is FormattedPlaceholder) value.getInput() else value
            val number = if (raw is Number || raw is CharSequence) adjusted(raw, fixed + variableOptions) else null
            val n = if (kind == "integer") number?.toLong()?.toDouble() else number?.toDouble()
            val formatted by lazy { formatter.format(n!!) }
            val category by lazy { rules?.select(formatted.fq) }
            return keys.map { key ->
                when {
                    CatchallKey.isCatchAll(key) -> key
                    n == null -> NO_MATCH
                    OptUtils.asNumber(key)?.toDouble()?.let { it == n } == true -> key
                    key == "other" -> NO_MATCH
                    rules != null && key == category -> key
                    rules == null && key == formatted.toString() -> key
                    else -> NO_MATCH
                }
            }.sortedWith(::compareKeys)
        }

        private fun adjusted(value: Any?, options: Map<String, Any?>): Number? {
            val strict = OptUtils.reportErrors(options)
            val offset = OptUtils.integer(options, strict, "icu:offset")
                ?: OptUtils.integer(fixed, strict, "icu:offset") ?: 0
            val operand = if (kind == "offset") offsetOperand(options, strict) else 0
            if (kind == "currency" && currency(options) == null && value !is CurrencyAmount) {
                throw IllegalArgumentException(INVALID_CURRENCY)
            }
            val percent = kind == "percent"
            val integer = kind == "integer"
            fun floating(n: Double): Double {
                val base = if (integer) floor(n) else n
                return (base - offset + operand) * if (percent) 100 else 1
            }
            return when (value) {
                null -> throw NullPointerException(NULL_ARGUMENT)
                is Long -> (value - offset + operand) * if (percent) 100 else 1
                // Kotlin/JS represents both Double and Int as JavaScript numbers.
                is Double -> floating(value)
                is Int -> (value - offset + operand) * if (percent) 100 else 1
                is BigDecimal -> {
                    var n = if (percent) value.multiply(BigDecimal.valueOf(100L)) else value
                    n = n.subtract(BigDecimal.valueOf(offset.toLong()))
                    if (operand == 0) n else n.add(BigDecimal.valueOf(operand.toLong()))
                }
                is Number -> floating(value.toDouble())
                is CurrencyAmount -> value.getNumber()
                else -> {
                    val n = OptUtils.asNumber(value.toString(), strict, "argument") ?: return null
                    val result = if (integer) n.toInt().toDouble() else n.toDouble() - offset + operand
                    if (percent) result * 100 else result
                }
            }
        }
    }

    private fun formatter(locale: ULocale, options: Map<String, Any?>): LocalizedNumberFormatter {
        val strict = OptUtils.reportErrors(options)
        fun text(key: String) = OptUtils.string(options, key)
        fun number(key: String) = OptUtils.integer(options, strict, key)
        text("icu:skeleton")?.let { return NumberFormatter.forSkeleton(it).locale(locale) }
        var nf = NumberFormatter.with()
        if (kind == "number") {
            val notation = when (text("notation")) {
                "scientific" -> Notation.scientific()
                "engineering" -> Notation.engineering()
                "compact" -> if (text("compactDisplay") == "long") Notation.compactLong() else Notation.compactShort()
                else -> Notation.simple()
            }
            nf = nf.notation(notation)
            number("minimumFractionDigits")?.let { nf = nf.precision(Precision.minFraction(it)) }
            number("maximumFractionDigits")?.let { nf = nf.precision(Precision.maxFraction(it)) }
            number("minimumSignificantDigits")?.let { nf = nf.precision(Precision.minSignificantDigits(it)) }
        }
        text("numberingSystem")?.takeIf { it.isNotEmpty() }?.let {
            nf = nf.symbols(NumberingSystem.getInstanceByName(it.lowercase()))
        }
        number("minimumIntegerDigits") // ICU 78 validates this option but does not apply it.
        number("maximumSignificantDigits")?.let { nf = nf.precision(Precision.maxSignificantDigits(it)) }
        nf = nf.sign(when (text("signDisplay")) {
            "always" -> SignDisplay.ALWAYS
            "exceptZero" -> SignDisplay.EXCEPT_ZERO
            "negative" -> SignDisplay.NEGATIVE
            "never" -> SignDisplay.NEVER
            else -> SignDisplay.AUTO
        })
        nf = nf.grouping(when (text("useGrouping")) {
            "always" -> GroupingStrategy.ON_ALIGNED
            "never" -> GroupingStrategy.OFF
            "min2" -> GroupingStrategy.MIN2
            else -> GroupingStrategy.AUTO
        })
        when (kind) {
            "integer" -> nf = nf.precision(Precision.integer())
            "percent" -> nf = nf.unit(NoUnit.PERCENT)
            "currency" -> {
                currency(options)?.let { nf = nf.unit(Currency.getInstance(it)) }
                nf = nf.unitWidth(when (text("currencyDisplay")) {
                    "narrowSymbol" -> UnitWidth.NARROW
                    "name" -> UnitWidth.FULL_NAME
                    "code" -> UnitWidth.ISO_CODE
                    "formalSymbol" -> UnitWidth.FORMAL
                    "never" -> UnitWidth.HIDDEN
                    else -> UnitWidth.SHORT
                })
            }
        }
        return nf.locale(locale)
    }

    private companion object {
        const val NULL_ARGUMENT = "Argument to format can't be null"
        const val INVALID_CURRENCY = "bad-option: the `currency` must be an ISO 4217 code."
        const val NO_MATCH = "\ufffdNO_MATCH\ufffe"

        fun offsetOperand(options: Map<String, Any?>, strict: Boolean): Int {
            val add = OptUtils.integer(options, strict, "add")
            val subtract = OptUtils.integer(options, strict, "subtract")
            if (add == null) return subtract?.let { -it } ?: throw IllegalArgumentException(
                "bad-option: :offset function needs an `add` or `subtract` option."
            )
            if (subtract != null) throw IllegalArgumentException(
                "bad-option: :offset function can't have both `add` and `subtract` options."
            )
            return add
        }

        fun currency(options: Map<String, Any?>): String? {
            val code = OptUtils.string(options, "currency") ?: return null
            if (code.length == 3 && code.all { it in 'a'..'z' || it in 'A'..'Z' }) return code
            if (OptUtils.reportErrors(options)) throw IllegalArgumentException(INVALID_CURRENCY)
            return null
        }

        fun compareKeys(left: String, right: String): Int = when {
            left == right -> 0
            left == NO_MATCH -> 1
            right == NO_MATCH -> -1
            CatchallKey.isCatchAll(left) -> 1
            CatchallKey.isCatchAll(right) -> -1
            OptUtils.asNumber(left) != null -> -1
            OptUtils.asNumber(right) != null -> 1
            else -> left.compareTo(right)
        }
    }
}
