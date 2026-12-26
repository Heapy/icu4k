// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.LocaleUtility as JavaUtility
import kotlin.test.*

class LocaleUtilityOracleTest {
    @Test fun javaLocaleIdentityAndFallback() {
        val ids = listOf("", "en", "_", "__", "___Z", "en_", "en_GB", "_FR", "in_ID", "iw_IL", "zh_Hant_TW",
            "es__abc_extra", "fr_CA_POSIX", "en-us", "en_US_", "en_US_POSIX_x", "ja_JP_JP", "th_TH_TH")
        for (id in ids) {
            val expected = JavaUtility.getLocaleFromName(id)
            val actual = LocaleUtility.getJavaLocaleFromName(id)
            assertEquals(expected, actual, id)
            assertEquals(JavaUtility.fallback(expected), LocaleUtility.fallback(actual), id)
            for (child in ids) {
                val loc = JavaUtility.getLocaleFromName(child)
                assertEquals(JavaUtility.isFallbackOf(expected, loc), LocaleUtility.isFallbackOf(actual, loc))
                assertEquals(JavaUtility.isFallbackOf(id, child), LocaleUtility.isFallbackOf(id, child))
            }
        }
    }
}
