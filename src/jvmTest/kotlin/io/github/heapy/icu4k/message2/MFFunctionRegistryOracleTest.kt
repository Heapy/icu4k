// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.message2

import com.ibm.icu.message2.MFFunctionRegistry as JRegistry
import com.ibm.icu.message2.PlainStringFormattedValue as JValue
import kotlin.test.Test
import kotlin.test.assertEquals

class MFFunctionRegistryOracleTest {
    @Test fun lookupAndTextValues() {
        val a = JRegistry.builder().setDefaultFunctionNameForType(Number::class.java, "e\u0301")
            .setDefaultFunctionNameForType(CharSequence::class.java, "str").build()
        val b = MFFunctionRegistry.builder().setDefaultFunctionNameForType(Number::class, "e\u0301")
            .setDefaultFunctionNameForType(CharSequence::class, "str").build()
        for (value in listOf(12, -0.5, 1L, "", StringBuilder("x"), true)) {
            assertEquals(a.getDefaultFunctionNameForType(value.javaClass), b.defaultFor(value))
            assertEquals(a.getDefaultFunctionNameForType(value.javaClass), b.getDefaultFunctionNameForType(value::class))
        }
        for (text in listOf("", "A", "A😀א")) {
            val x = JValue(text)
            val y = PlainStringFormattedValue(text)
            assertEquals(x.length, y.length)
            assertEquals(x.appendTo(StringBuilder()).toString(), y.appendTo(StringBuilder()).toString())
            for (i in text.indices) assertEquals(x[i], y[i])
        }
    }
}
