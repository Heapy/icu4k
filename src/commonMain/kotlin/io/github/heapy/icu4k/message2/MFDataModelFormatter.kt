// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.message2.MFDataModel.*
import io.github.heapy.icu4k.message2.MessageFormatter.BidiIsolation
import io.github.heapy.icu4k.message2.MessageFormatter.ErrorHandlingBehavior
import io.github.heapy.icu4k.text.dateFormatCalendarInput
import io.github.heapy.icu4k.text.dateFormatClassName
import io.github.heapy.icu4k.util.Calendar
import io.github.heapy.icu4k.util.CurrencyAmount
import io.github.heapy.icu4k.util.Date
import io.github.heapy.icu4k.util.ULocale

internal class MFDataModelFormatter(
    private val model: Message,
    private val locale: ULocale,
    private val errors: ErrorHandlingBehavior,
    private val isolation: BidiIsolation,
    private val functions: MFFunctionRegistry,
) {
    private class Resolved(val value: Any?, val name: String?, val options: Map<String, Any?>)
    private val strict = errors == ErrorHandlingBehavior.STRICT

    fun format(arguments: Map<String, Any?>): String {
        val scope = Scope(arguments)
        scope.declare()
        val pattern = when (model) {
            is PatternMessage -> model.pattern
            is SelectMessage -> scope.select(model)
        }
        return buildString {
            for (part in pattern.parts) {
                when (part) {
                    is StringPart -> append(part.value)
                    is Expression -> {
                        val formatted = scope.format(part)
                        val control = if (isolation == BidiIsolation.NONE) null else when (formatted.getDirectionality()) {
                            Directionality.LTR -> if (formatted.getIsolate()) '\u2066' else null
                            Directionality.RTL -> '\u2067'
                            else -> '\u2068'
                        }
                        if (control != null) append(control)
                        append(formatted.toString())
                        if (control != null) append('\u2069')
                    }
                }
            }
        }
    }

    private fun factory(name: String?): FunctionFactory? = standard[name] ?: functions.getFunction(name)

    private fun defaultName(value: Any): String = when (value) {
        is Date, is Calendar -> "datetime"
        is CurrencyAmount -> "currency"
        is Number -> "number"
        is CharSequence -> "string"
        else -> {
            val type = dateFormatClassName(value)
            when {
                type == "java.time.Month" || type == "java.time.DayOfWeek" -> "date"
                dateFormatCalendarInput(value) != null -> "datetime"
                else -> functions.defaultFor(value) ?: throw IllegalArgumentException(
                    "Object to format without a function, and unknown type: $type"
                )
            }
        }
    }

    private inner class Scope(arguments: Map<String, Any?>) {
        private val args = arguments.mapKeys { StringUtils.toNfc(it.key) }
        private val locals = mutableMapOf<String, FormattedPlaceholder>()

        private fun resolve(ref: LiteralOrVariableRef): Any? = when (ref) {
            is Literal -> ref.value
            is VariableRef -> locals[ref.name] ?: args[StringUtils.toNfc(ref.name)]
        }

        fun declare() {
            for (declaration in model.declarations) {
                try {
                    val value = declaration.value ?: throw IllegalArgumentException("unexpected null expression")
                    locals[StringUtils.toNfc(declaration.name)] = format(value)
                } catch (e: IllegalArgumentException) {
                    if (strict) throw e
                } catch (_: Exception) {
                    // ICU discards other declaration failures and continues resolving later bindings.
                }
            }
        }

        fun format(expr: Expression): FormattedPlaceholder {
            val fallback: String
            val fn: FunctionRef?
            val options = mutableMapOf<String, Any?>()
            var name: String? = null
            var operand: Any? = null
            when (expr) {
                is VariableExpression -> {
                    fallback = "{$" + expr.arg.name + "}"
                    fn = expr.function
                    val value = resolve(expr.arg)
                    if (value is FormattedPlaceholder) {
                        val previous = value.getInput()
                        if (previous is Resolved) {
                            operand = previous.value
                            name = previous.name
                            options.putAll(previous.options)
                        } else operand = previous
                    } else operand = value
                }
                is FunctionExpression -> {
                    fn = expr.function
                    fallback = "{:" + fn.name + "}"
                }
                is LiteralExpression -> {
                    fn = expr.function
                    operand = expr.arg.value
                    fallback = "{|$operand|}"
                }
                is Markup -> return FormattedPlaceholder(expr, PlainStringFormattedValue(""))
            }
            if (fn != null) {
                name = fn.name
                for (option in fn.options.values) options[StringUtils.toNfc(option.name)] = resolve(option.value)
            }
            val factory = factory(if (name.isNullOrEmpty() && operand != null) defaultName(operand) else name)
            if (factory == null) {
                if (strict) throw IllegalArgumentException("unable to find function at $fallback")
                return FormattedPlaceholder(expr, PlainStringFormattedValue(fallback))
            }
            options[OptUtils.ERROR_POLICY] = errors.name
            val rendered = factory.create(locale, options).format(operand, args)
            if (rendered == null && strict) throw IllegalArgumentException("unable to format string at $fallback")
            val resolved = Resolved(if (rendered == null) operand else rendered.getInput(), name?.let(StringUtils::toNfc), options)
            return FormattedPlaceholder(resolved, PlainStringFormattedValue(rendered?.toString() ?: fallback),
                rendered?.getDirectionality() ?: Directionality.LTR, rendered?.getIsolate() ?: false)
        }

        private fun selector(expr: Expression): Resolved {
            val local = if (expr is VariableExpression) locals[expr.arg.name] else null
            return when (val input = (local ?: format(expr)).getInput()) {
                is Resolved -> input
                is VariableExpression -> Resolved(resolve(input.arg), input.function?.name, emptyMap())
                is LiteralExpression -> Resolved(input.arg, input.function?.name, emptyMap())
                else -> Resolved(null, null, emptyMap())
            }
        }

        fun select(select: SelectMessage): Pattern {
            val selectors = select.selectors.map(::selector)
            val factories = selectors.map {
                (factory(it.name) ?: throw IllegalArgumentException("Unknown selector type: " + it.name))
                    .create(locale, it.options)
            }
            val preferences = selectors.mapIndexed { i, selector ->
                val keys = select.variants.map { variant ->
                    when (val key = variant.keys[i]) {
                        is Literal -> key.value
                        is CatchallKey -> CatchallKey.AS_KEY_STRING
                        is Variant -> throw IllegalArgumentException("Literal expected, but got $key")
                    }
                }
                factories[i].matches(selector.value, keys, selector.options)
            }
            // Stable lexicographic minimization is equivalent to ICU's stable sorts from right to left.
            var winner: Variant? = null
            var best = IntArray(selectors.size)
            var scores = IntArray(selectors.size)
            candidates@ for (variant in select.variants) {
                var comparison = 0
                for (i in preferences.indices) {
                    val matches = preferences[i]
                    val key = variant.keys[i]
                    val score = when (key) {
                        is Literal -> matches!!.indexOf(key.value)
                        is CatchallKey -> matches?.size ?: Int.MAX_VALUE
                        is Variant -> throw IllegalArgumentException("Literal expected")
                    }
                    if (score < 0) continue@candidates
                    scores[i] = score
                    if (comparison == 0) comparison = score.compareTo(best[i])
                }
                if (winner == null || comparison < 0) {
                    winner = variant
                    val previous = best
                    best = scores
                    scores = previous
                }
            }
            return winner?.value ?: throw IllegalArgumentException("The selection went wrong, cannot select any option.")
        }
    }

    private companion object {
        val standard: Map<String, FunctionFactory> = buildMap {
            for (name in listOf("datetime", "date", "time")) put(name, DateTimeFunctionFactory(name))
            for (name in listOf("number", "integer", "currency", "percent", "offset")) put(name, NumberFunctionFactory(name))
            put("string", TextFunctionFactory())
            put("icu:gender", TextFunctionFactory())
        }
    }
}
