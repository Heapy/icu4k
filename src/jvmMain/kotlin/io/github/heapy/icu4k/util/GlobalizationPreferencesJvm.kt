// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.ICUClassLoaderResourceLoader

fun GlobalizationPreferences.getResourceBundle(baseName: String, loader: ClassLoader): UResourceBundle =
    getResourceBundle(baseName, ICUClassLoaderResourceLoader(loader))
