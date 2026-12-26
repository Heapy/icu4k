// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2007, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.util.ULocale

/** Legacy three-component locale IDs. Underscores after the second belong to the variant. */
object LocaleUtility {
    internal inline fun <L> split(name: String, create: (String, String, String) -> L): L {
        val first = name.indexOf('_')
        if (first < 0) return create(name, "", "")
        val second = name.indexOf('_', first + 1)
        if (second < 0) return create(name.take(first), name.substring(first + 1), "")
        return create(name.take(first), name.substring(first + 1, second), name.substring(second + 1))
    }

    fun getLocaleFromName(name: String): ULocale = split(name, ::ULocale)

    fun isFallbackOf(parent: String, child: String): Boolean =
        child.startsWith(parent) && (child.length == parent.length || child[parent.length] == '_')

    fun isFallbackOf(parent: ULocale, child: ULocale): Boolean = isFallbackOf(parent.getName(), child.getName())

    internal inline fun <L> fallback(language: String, country: String, variant: String,
                                     create: (String, String, String) -> L): L? = when {
        variant.isNotEmpty() -> create(language, country, "")
        country.isNotEmpty() -> create(language, "", "")
        language.isNotEmpty() -> create("", "", "")
        else -> null
    }

    fun fallback(locale: ULocale): ULocale? =
        fallback(locale.getLanguage(), locale.getCountry(), locale.getVariant(), ::ULocale)
}
