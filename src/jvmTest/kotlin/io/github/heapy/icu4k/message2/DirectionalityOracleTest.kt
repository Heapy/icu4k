// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.message2

import com.ibm.icu.util.ULocale as JLocale
import io.github.heapy.icu4k.lang.UScript
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals

class DirectionalityOracleTest {
    @Test fun compareAvailableLocalesAndAllScriptSubtags() {
        val ids = JLocale.getAvailableLocales().map { it.name } +
            (0 until UScript.CODE_LIMIT).map { "und_" + UScript.getShortName(it) }
        for (id in ids) assertEquals(JLocale(id).isRightToLeft, ULocale(id).isRightToLeft(), id)
    }
}
