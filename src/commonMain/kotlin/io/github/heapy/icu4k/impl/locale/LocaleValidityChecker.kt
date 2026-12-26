// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2015-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.locale

import io.github.heapy.icu4k.impl.ValidIdentifiers
import io.github.heapy.icu4k.impl.ValidIdentifiers.Datasubtype
import io.github.heapy.icu4k.impl.ValidIdentifiers.Datatype
import io.github.heapy.icu4k.impl.locale.KeyTypeData.ValueType
import io.github.heapy.icu4k.util.IllformedLocaleException
import io.github.heapy.icu4k.util.ULocale

/** Checks locale fields and the BCP 47 Unicode and transform extensions against CLDR. */
class LocaleValidityChecker(datasubtypes: Set<Datasubtype>) {
    private val allowed = Datasubtype.entries.filterTo(linkedSetOf()) { it in datasubtypes }
    private val allowsDeprecated = Datasubtype.deprecated in allowed

    init { require(allowed.isNotEmpty()) { "Collection is empty" } }
    constructor(vararg datasubtypes: Datasubtype) : this(datasubtypes.toSet())
    fun getDatasubtypes(): Set<Datasubtype> = allowed.toSet()

    class Where {
        var fieldFailure: Datatype? = null
        var codeFailure: String? = null

        fun set(datatype: Datatype?, code: String?): Boolean {
            fieldFailure = datatype
            codeFailure = code
            return false
        }

        override fun toString(): String = if (fieldFailure == null) "OK" else "{$fieldFailure, $codeFailure}"
    }

    fun isValid(locale: ULocale, where: Where): Boolean {
        where.set(null, null)
        val language = locale.getLanguage()
        if (!valid(Datatype.language, language, where)) {
            if (language != "x") return false
            where.set(null, null)
            return true
        }
        if (!valid(Datatype.script, locale.getScript(), where) ||
            !valid(Datatype.region, locale.getCountry(), where)) return false
        for (variant in locale.getVariant().split('-', '_')) if (!valid(Datatype.variant, variant, where)) return false
        for (key in locale.getExtensionKeys()) {
            val type = when (key) {
                'x' -> return true
                't' -> Datatype.t
                'u' -> Datatype.u
                else -> return where.set(Datatype.illegal, key.toString())
            }
            val extension = locale.getExtension(key) ?: return where.set(Datatype.illegal, key.toString())
            if (!validExtension(locale, type, extension, where)) return false
        }
        return true
    }

    private fun valid(type: Datatype, code: String, where: Where): Boolean {
        if (code.isEmpty() || type == Datatype.variant && code.equals("posix", ignoreCase = true)) return true
        return ValidIdentifiers.isValid(type, allowed, code) != null || where.set(type, code)
    }

    private fun validExtension(locale: ULocale, type: Datatype, text: String, where: Where): Boolean {
        val tags = text.split('-', '_')
        var i = 0
        if (type == Datatype.t) {
            // The optional source language ends at the first key whose second character is a digit.
            while (i < tags.size && (tags[i].length != 2 || tags[i][1] > '9')) i++
            if (i > 0 && !validTransformedLocale(tags.take(i).joinToString("-"), where)) return false
        }
        while (i < tags.size) {
            val id = tags[i++]
            if (id.length != 2) return where.set(Datatype.illegal, type.name)
            val key = KeyTypeData.toBcpKey(id) ?: return where.set(type, id)
            if (!allowsDeprecated && KeyTypeData.isDeprecated(key)) return where.set(type, key)
            val valueType = KeyTypeData.getValueType(key)
            val start = i
            var prefix = ""
            val seen = if (key == "kr") mutableSetOf<String>() else null
            while (i < tags.size && tags[i].length != 2) {
                var tag = tags[i++]
                if (valueType == ValueType.single && i > start + 1) return where.set(type, "$key-$tag")
                if (valueType == ValueType.incremental) {
                    prefix = if (prefix.isEmpty()) tag else "$prefix-$tag"
                    tag = prefix
                }
                when (key) {
                    "x0" -> continue
                    "vt" -> if ((tag.toIntOrNull(16) ?: -1) !in 0..0x10ffff) return where.set(type, "$key-$tag")
                    "kr" -> if (!seen!!.add(if (tag == "zzzz") "others" else tag) || !isReorder(tag)) {
                        return where.set(type, "$key-$tag")
                    }
                    "sd" -> if (!isSubdivision(locale, tag)) return where.set(type, "$key-$tag")
                    "rg" -> {
                        if (tag.length < 6 || !tag.endsWith("zzzz")) return where.set(type, tag)
                        if (!valid(Datatype.region, tag.dropLast(4), where)) return false
                    }
                    else -> if (KeyTypeData.toBcpType(key, tag) == null ||
                        !allowsDeprecated && KeyTypeData.isDeprecated(key, tag)) return where.set(type, "$key-$tag")
                }
            }
        }
        return true
    }

    private fun validTransformedLocale(tag: String, where: Where): Boolean {
        val locale = try {
            ULocale.Builder().setLanguageTag(tag).build()
        } catch (e: IllformedLocaleException) {
            return where.set(Datatype.t, tag.substring(e.getErrorIndex().coerceIn(0, tag.length)).substringBefore('-'))
        }
        return isValid(locale, where)
    }

    private fun isSubdivision(locale: ULocale, tag: String): Boolean {
        if (tag.length < 3) return false
        val region = tag.take(if (tag[0] <= '9') 3 else 2)
        if (ValidIdentifiers.isValid(Datatype.subdivision, allowed, region, tag.drop(region.length)) == null) return false
        val localeRegion = locale.getCountry().ifEmpty { ULocale.addLikelySubtags(locale).getCountry() }
        return AsciiUtil.caseIgnoreMatch(region, localeRegion)
    }

    private fun isReorder(tag: String): Boolean = when (AsciiUtil.toLowerString(tag)) {
        "space", "punct", "symbol", "currency", "digit", "others", "zzzz" -> true
        "zinh", "zyyy" -> false
        else -> ValidIdentifiers.isValid(Datatype.script, regularOnly, tag) != null
    }

    private companion object {
        val regularOnly = setOf(Datasubtype.regular)
    }
}
