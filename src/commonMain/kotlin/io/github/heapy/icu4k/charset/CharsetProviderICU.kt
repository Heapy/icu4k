// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2006-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.impl.ICUResourceLoader
import io.github.heapy.icu4k.impl.InvalidFormatException
import io.github.heapy.icu4k.util.ICUUncheckedIOException

/** Resolves the aliases from cnvalias.icu and opens ICU converters. */
class CharsetProviderICU {
    fun charsetForName(charsetName: String): CharsetICU? {
        val name = charsetName.removeSuffix(SWAP)
        val canonical = getICUCanonicalName(name).orEmpty().ifEmpty { name }
        return open(canonical, if (name.length == charsetName.length) "" else SWAP)
    }

    /** Load a converter directly from [classPath], without applying alias resolution. */
    fun charsetForName(charsetName: String, classPath: String, loader: ICUResourceLoader? = null): CharsetICU? =
        try {
            val codec = CharsetCodec.mbcs(MBCSConverterData.load(charsetName, classPath, loader))
            CharsetICU(charsetName.substringBefore(SWAP), charsetName, emptySet(), codec)
        } catch (_: InvalidFormatException) {
            null
        }

    fun charsets(): Iterator<CharsetICU> = available.iterator()

    companion object {
        private const val SWAP = ",swaplfnl"

        private val available by lazy {
            getAllNames().mapNotNull { open(it, "") }
        }

        private fun open(name: String, options: String): CharsetICU? = try {
            val codec = CharsetCodec.fromName(name + options)
            val aliases = buildSet {
                repeat(UConverterAlias.countAliases(name)) { index ->
                    val alias = UConverterAlias.getAlias(name, index)
                    if (alias != null && ',' !in alias) add(alias)
                }
            }
            CharsetICU(name.substringBefore(SWAP), checkNotNull(getJavaCanonicalName(name)), aliases, codec)
        } catch (_: InvalidFormatException) {
            null
        } catch (_: ICUUncheckedIOException) {
            null
        }

        fun getICUCanonicalName(enc: String?): String? {
            if (enc == null) return null
            return UConverterAlias.getCanonicalName(enc, "MIME")
                ?: UConverterAlias.getCanonicalName(enc, "IANA")
                ?: UConverterAlias.getAlias(enc, 0)
                ?: if (enc.startsWith("x-", ignoreCase = true)) UConverterAlias.getAlias(enc.substring(2), 0).orEmpty()
                else ""
        }

        fun getJavaCanonicalName(charsetName: String?): String? {
            if (charsetName == null) return null
            UConverterAlias.getStandardName(charsetName, "MIME")?.let { return it }
            UConverterAlias.getStandardName(charsetName, "IANA")?.let { return it }
            repeat(UConverterAlias.countAliases(charsetName)) {
                val alias = UConverterAlias.getAlias(charsetName, it)
                if (alias != null && alias.startsWith("x-")) return alias
            }
            val name = UConverterAlias.getStandardName(charsetName, "UTR22")
                ?: (if (',' in charsetName) UConverterAlias.getAlias(charsetName, 1) else null)
                ?: charsetName
            return "x-" + name
        }

        /** Canonical Java names of converters with a working implementation and available data. */
        fun getAvailableNames(): Array<String> = Array(available.size) { available[it].name() }

        /** Every name in ICU's alias table, including converters without bundled data. */
        fun getAllNames(): Array<String> =
            Array(UConverterAlias.countAvailable()) { checkNotNull(UConverterAlias.getAvailableName(it)) }
    }
}
