// © 2016 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import java.util.Locale

fun ICULocaleService.getAvailableLocales(): Array<Locale> =
    getVisibleIDs().map { LocaleUtility.getJavaLocaleFromName(it) }.toTypedArray()

@Suppress("DEPRECATION")
fun LocaleUtility.getJavaLocaleFromName(name: String): Locale = split(name, ::Locale)

fun LocaleUtility.isFallbackOf(parent: Locale, child: Locale): Boolean = isFallbackOf(parent.toString(), child.toString())

@Suppress("DEPRECATION")
fun LocaleUtility.fallback(locale: Locale): Locale? = fallback(locale.language, locale.country, locale.variant, ::Locale)
