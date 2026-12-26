// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.ULocale
import io.github.heapy.icu4k.util.forLocale
import io.github.heapy.icu4k.util.toLocale
import java.io.Reader
import java.util.Locale

fun SpoofChecker.Builder.setData(reader: Reader): SpoofChecker.Builder = setData(reader.buffered().lineSequence())

@Deprecated("Whole-script data is no longer used.")
fun SpoofChecker.Builder.setData(reader: Reader, @Suppress("UNUSED_PARAMETER") wholeScript: Reader): SpoofChecker.Builder =
    setData(reader)

fun SpoofChecker.Builder.setAllowedJavaLocales(locales: Set<Locale>): SpoofChecker.Builder =
    setAllowedLocales(locales.mapTo(mutableSetOf()) { ULocale.forLocale(it)!! })

fun SpoofChecker.getAllowedJavaLocales(): Set<Locale> = getAllowedLocales().mapTo(mutableSetOf()) { it.toLocale() }
