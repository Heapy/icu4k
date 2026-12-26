// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.util.ULocale
import kotlin.test.*

class LocaleUtilityTest {
    @Test fun componentFallback() {
        var current: ULocale? = LocaleUtility.getLocaleFromName("en_US_POSIX_X")
        for (id in listOf("en_US_POSIX_X", "en_US", "en", "")) {
            assertEquals(id, current!!.getName())
            current = LocaleUtility.fallback(current)
        }
        assertNull(current)
        assertTrue(LocaleUtility.isFallbackOf("de", "de_AT"))
        assertTrue(LocaleUtility.isFallbackOf(ULocale("fr"), ULocale("fr")))
        assertFalse(LocaleUtility.isFallbackOf("de", "den"))
        assertFalse(LocaleUtility.isFallbackOf("", "fr"))
    }
}
