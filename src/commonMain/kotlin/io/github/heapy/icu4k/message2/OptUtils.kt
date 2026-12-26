// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.util.ULocale

internal object OptUtils {
    private val numeric = Regex("""^-?(0|[1-9][0-9]*)(\.[0-9]+)?([eE][+\-]?[0-9]+)?$""")

    fun asNumber(value: Any?, reportErrors: Boolean = false, key: String = ""): Number? {
        if (value is Number) return value
        if (value is CharSequence && numeric.matches(value)) {
            value.toString().toDoubleOrNull()?.let { return it }
        }
        if (reportErrors) throw IllegalArgumentException("bad-operand: $key must be numeric")
        return null
    }

    fun integer(options: Map<String, Any?>, reportErrors: Boolean, key: String): Int? =
        options[key]?.let { asNumber(it, reportErrors, key)?.toInt() }

    fun string(options: Map<String, Any?>, key: String): String? = (options[key] as? CharSequence)?.toString()
    fun reportErrors(options: Map<String, Any?>): Boolean = string(options, ERROR_POLICY) == "STRICT"

    fun locale(options: Map<String, Any?>, default: ULocale?): ULocale {
        val tag = string(options, "u:locale")
        if (tag != null) {
            try {
                return ULocale.forLanguageTag(tag.replace('_', '-'))
            } catch (_: IllegalArgumentException) {
                if (reportErrors(options)) throw IllegalArgumentException("bad-operand: u:locale must be a valid BCP 47 language tag")
            }
        }
        return default ?: ULocale.getDefault()
    }

    fun direction(options: Map<String, Any?>, locale: ULocale? = null): Directionality =
        when (string(options, "u:dir")) {
            "rtl" -> Directionality.RTL
            "ltr" -> Directionality.LTR
            "auto" -> Directionality.AUTO
            "inherit" -> Directionality.INHERIT
            else -> if (locale == null) Directionality.UNKNOWN else Directionality.of(locale)
        }

    const val ERROR_POLICY = "icu:impl:errorPolicy"
}
