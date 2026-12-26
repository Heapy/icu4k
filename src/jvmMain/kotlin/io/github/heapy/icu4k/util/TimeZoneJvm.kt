// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.util

@Deprecated("This API is ICU internal only.")
fun TimeZone.Companion.forLocaleOrDefault(locale: java.util.Locale?): TimeZone = forULocaleOrDefault(ULocale.forLocale(locale))

fun TimeZone.getDisplayName(locale: java.util.Locale?): String? = getDisplayName(ULocale.forLocale(locale))
fun TimeZone.getDisplayName(daylight: Boolean, style: Int, locale: java.util.Locale?): String? =
    getDisplayName(daylight, style, ULocale.forLocale(locale))
