// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals

class DirectionalityTest {
    @Test fun explicitScriptOverridesLanguage() {
        assertEquals(Directionality.INHERIT, Directionality.of(null))
        for (locale in listOf("he", "ar", "fa", "en_Hebr", "pa_PK", "ff_Adlm")) {
            assertEquals(Directionality.RTL, Directionality.of(ULocale(locale)), locale)
        }
        for (locale in listOf("en", "ja", "fa_Cyrl", "ar_Latn", "pa_IN", "xx_Qaaa")) {
            assertEquals(Directionality.LTR, Directionality.of(ULocale(locale)), locale)
        }
    }
}
