// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2009-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.util.MissingResourceException
import io.github.heapy.icu4k.util.UResourceBundle
import io.github.heapy.icu4k.util.VersionInfo

object ICUDataVersion {
    fun getDataVersion(): VersionInfo? = try {
        val version = UResourceBundle.getBundleInstance(ICUData.ICU_BASE_NAME, "icuver")["DataVersion"]
        VersionInfo.getInstance(version.getString())
    } catch (_: MissingResourceException) {
        null
    }
}
