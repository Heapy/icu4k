// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class NumberFunctionFactoryTest {
    private fun create(kind: String, vararg options: Pair<String, Any?>): Function =
        NumberFunctionFactory(kind).create(ULocale("en"), mapOf(*options))

    @Test
    fun numbersCurrenciesAndOffsets() {
        assertEquals("12.50", create("number", "minimumFractionDigits" to "2").formatToString(12.5, emptyMap()))
        assertEquals("2K", create("number", "notation" to "compact").formatToString(2000L, emptyMap()))
        assertEquals("-2", create("integer").formatToString(-2.9, emptyMap()))
        assertEquals("$3.00", create("currency", "currency" to "USD").formatToString(3, emptyMap()))
        assertEquals("12%", create("percent").formatToString(0.12, emptyMap()))
        assertEquals("5", create("offset", "subtract" to 3).formatToString(8, emptyMap()))
        assertEquals("5.75", create("offset", "subtract" to 3).formatToString(8.75, emptyMap()))
        assertEquals("4,294,967,296.5", create("number").formatToString(4294967296.5, emptyMap()))
        assertFailsWith<IllegalArgumentException> { create("offset").format(1, emptyMap()) }
        assertFailsWith<IllegalArgumentException> { create("currency").format(1, emptyMap()) }
    }

    @Test
    fun exactKeyPrecedesPluralThenFallback() {
        val fallback = MFDataModel.CatchallKey.AS_KEY_STRING
        val keys = listOf("two", "one", "1", fallback)
        assertEquals(listOf("1", "one", fallback), create("number").matches(1, keys, emptyMap())!!.take(3))
        val ordinal = create("number", "select" to "ordinal")
        assertEquals("two", ordinal.matches(22, keys, emptyMap())!!.first())
        val rounded = create("number", "maximumFractionDigits" to "0")
        assertEquals("one", rounded.matches(1.1, keys, emptyMap())!!.first())
        assertEquals(fallback, create("number", "select" to "exact").matches(22, keys, emptyMap())!!.first())
    }
}
