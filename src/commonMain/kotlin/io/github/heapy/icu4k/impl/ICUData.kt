// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2004-2014, International Business Machines Corporation and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.impl.data.ICUResourceRegistry

/** Version-pinned ICU resources available identically on JVM, JS and Native. */
object ICUData {
    internal const val PACKAGE_NAME = "icudt78b"
    const val ICU_BUNDLE = "data/icudata"
    const val ICU_BASE_NAME = "com/ibm/icu/impl/$ICU_BUNDLE"
    const val ICU_COLLATION_BASE_NAME = "$ICU_BASE_NAME/coll"
    const val ICU_BRKITR_NAME = "brkitr"
    const val ICU_BRKITR_BASE_NAME = "$ICU_BASE_NAME/$ICU_BRKITR_NAME"
    const val ICU_RBNF_BASE_NAME = "$ICU_BASE_NAME/rbnf"
    const val ICU_TRANSLIT_BASE_NAME = "$ICU_BASE_NAME/translit"
    const val ICU_LANG_BASE_NAME = "$ICU_BASE_NAME/lang"
    const val ICU_CURR_BASE_NAME = "$ICU_BASE_NAME/curr"
    const val ICU_REGION_BASE_NAME = "$ICU_BASE_NAME/region"
    const val ICU_ZONE_BASE_NAME = "$ICU_BASE_NAME/zone"
    const val ICU_UNIT_BASE_NAME = "$ICU_BASE_NAME/unit"

    internal fun visitResources(directory: String, visitor: (String) -> Unit) {
        val prefix = directory.removePrefix("/")
        if (!prefix.startsWith("$ICU_BASE_NAME/")) return
        val folder = prefix.removePrefix("$ICU_BASE_NAME/")
        for (name in ICUResourceRegistry.names(folder)) if (name.startsWith(folder)) {
            val relative = name.substring(folder.length)
            if ('/' !in relative) visitor(relative)
        }
    }
    private fun itemPath(name: String): String = name.removePrefix("/").removePrefix("$ICU_BASE_NAME/")
    fun exists(resourceName: String): Boolean {
        val path = itemPath(resourceName)
        return path in ICUResourceRegistry.names(path)
    }

    /** Returns a private copy, so callers cannot mutate cached resource data. */
    fun getBytes(resourceName: String): ByteArray? = ICUResourceRegistry.getBytes(itemPath(resourceName))
}
