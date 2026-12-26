// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.message2.MFDataModel.CatchallKey
import io.github.heapy.icu4k.util.ULocale

internal class TextFunctionFactory : FunctionFactory {
    override fun create(locale: ULocale, fixedOptions: Map<String, Any?>): Function =
        TextFunction(OptUtils.direction(fixedOptions))

    private class TextFunction(private val direction: Directionality) : Function {
        override fun format(toFormat: Any?, variableOptions: Map<String, Any?>): FormattedPlaceholder =
            FormattedPlaceholder(toFormat, PlainStringFormattedValue(toFormat.toString()), direction, true)

        override fun matches(value: Any?, keys: List<String>, variableOptions: Map<String, Any?>): List<String> {
            if (value == null) {
                if (OptUtils.reportErrors(variableOptions)) {
                    throw IllegalArgumentException("unresolved-variable: argument to match on can't be null")
                }
                return emptyList()
            }
            val text = value.toString()
            return keys.filter { CatchallKey.isCatchAll(it) || it == text }.sorted()
        }
    }
}
