// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2015-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.impl.locale.AsciiUtil
import io.github.heapy.icu4k.impl.locale.localeReadOnlyMap
import io.github.heapy.icu4k.impl.locale.localeReadOnlySet
import io.github.heapy.icu4k.util.UResourceBundle

/** CLDR's identifier status tables from supplementalData/idValidity. */
object ValidIdentifiers {
    enum class Datatype { currency, language, region, script, subdivision, unit, variant, u, t, x, illegal }
    enum class Datasubtype { deprecated, private_use, regular, special, unknown, macroregion, reserved }

    class ValiditySet(plainData: Set<String>, makeMap: Boolean) {
        val regularData: Set<String>?
        val subdivisionData: Map<String, Set<String>>?

        init {
            if (makeMap) {
                val regions = mutableMapOf<String, MutableSet<String>>()
                for (id in plainData) {
                    val separator = id.indexOf('-')
                    val prefix = if (separator >= 0) separator else if (id.first() < 'A') 3 else 2
                    val key = id.substring(0, prefix)
                    val value = id.substring(if (separator >= 0) separator + 1 else prefix)
                    regions.getOrPut(key) { linkedSetOf() }.add(value)
                }
                regularData = null
                subdivisionData = localeReadOnlyMap(regions.mapValues { localeReadOnlySet(it.value) })
            } else {
                regularData = localeReadOnlySet(plainData.toSet())
                subdivisionData = null
            }
        }

        operator fun contains(code: String): Boolean {
            regularData?.let { return code in it }
            val separator = code.indexOf('-')
            if (separator < 0) return false
            return contains(code.substring(0, separator), code.substring(separator + 1))
        }

        fun contains(key: String, value: String): Boolean = subdivisionData?.get(key)?.contains(value) == true
        override fun toString(): String = (regularData ?: subdivisionData).toString()
    }

    private val validity by lazy {
        val bundle = UResourceBundle.getBundleInstance(ICUData.ICU_BASE_NAME, "supplementalData")["idValidity"]
        val types = mutableMapOf<Datatype, Map<Datasubtype, ValiditySet>>()
        for (i in 0 until bundle.getSize()) {
            val table = bundle[i]
            val type = Datatype.valueOf(table.getKey()!!)
            val subtypes = mutableMapOf<Datasubtype, ValiditySet>()
            for (j in 0 until table.getSize()) {
                val entry = table[j]
                val subtype = Datasubtype.valueOf(entry.getKey()!!)
                val values = linkedSetOf<String>()
                if (entry.getType() == UResourceBundle.STRING) addRange(entry.getString(), values)
                else for (item in entry.getStringArray()) addRange(item, values)
                subtypes[subtype] = ValiditySet(values, type == Datatype.subdivision)
            }
            types[type] = localeReadOnlyMap(subtypes)
        }
        localeReadOnlyMap(types)
    }

    private fun addRange(item: String, values: MutableSet<String>) {
        val code = AsciiUtil.toLowerString(item)
        val separator = code.indexOf('~')
        if (separator < 0) values.add(code)
        else StringRange.expand(code.substring(0, separator), code.substring(separator + 1), false, values)
    }

    fun getData(): Map<Datatype, Map<Datasubtype, ValiditySet>> = validity

    fun isValid(datatype: Datatype, datasubtypes: Set<Datasubtype>, code: String): Datasubtype? {
        val table = validity[datatype] ?: return null
        val id = AsciiUtil.toLowerString(code)
        return datasubtypes.firstOrNull { table[it]?.contains(id) == true }
    }

    fun isValid(datatype: Datatype, datasubtypes: Set<Datasubtype>, code: String, value: String): Datasubtype? {
        val table = validity[datatype] ?: return null
        val key = AsciiUtil.toLowerString(code)
        val part = AsciiUtil.toLowerString(value)
        return datasubtypes.firstOrNull { table[it]?.contains(key, part) == true }
    }
}
