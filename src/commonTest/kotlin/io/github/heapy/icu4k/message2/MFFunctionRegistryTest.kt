// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.text.ConstrainedFieldPosition
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class MFFunctionRegistryTest {
    private open class Base
    private class Child : Base()

    @Test
    fun nfcKeysAndRuntimeSupertypeMatching() {
        val factory = TextFunctionFactory()
        val builder = MFFunctionRegistry.builder().setFunction("e\u0301", factory)
            .setDefaultFunctionNameForType(Base::class, "e\u0301")
            .setDefaultFunctionNameForType(CharSequence::class, "chars")
        val registry = builder.build()
        builder.clearDefaultFunctionNames().clearFunctions()
        assertSame(factory, registry.getFunction("é"))
        assertEquals(setOf("é"), registry.getFunctionNames())
        assertEquals("é", registry.defaultFor(Child()))
        assertEquals("chars", registry.getDefaultFunctionNameForType(String::class))
        val copy = builder.addAll(registry).removeFunction("é").removeDefaultFunctionNameForType(Base::class).build()
        assertNull(copy.getFunction("e\u0301"))
        assertNull(copy.defaultFor(Child()))
        assertEquals(setOf(CharSequence::class), copy.getDefaultFunctionTypes())
    }

    @Test
    fun textFormattingAndSelectorOptions() {
        val f = TextFunctionFactory().create(ULocale.ROOT, mapOf("u:dir" to "rtl"))
        val text = f.format("abc", emptyMap())!!
        assertEquals(Directionality.RTL, text.getDirectionality())
        assertTrue(text.getIsolate())
        assertEquals("abc", text.getInput())
        assertEquals("abc", text.toString())
        assertEquals("bc", text.getFormattedValue().subSequence(1, 3).toString())
        assertFalse(text.getFormattedValue().nextPosition(ConstrainedFieldPosition()))
        assertEquals('a', text.getFormattedValue().toCharacterIterator().first())
        assertEquals(">abc", text.getFormattedValue().appendTo(StringBuilder(">")).toString())
        assertEquals(listOf("red"), f.matches("red", listOf("green", "red"), emptyMap()))
        assertFailsWith<IllegalArgumentException> { f.matches(null, listOf("x"), mapOf(OptUtils.ERROR_POLICY to "STRICT")) }
    }

    @Test
    fun numericOptionGrammar() {
        assertEquals(-1250.0, OptUtils.asNumber("-1.25e+3"))
        for (invalid in listOf("01", "+1", ".1", "1.", "NaN", "Infinity", " 1", "1e")) {
            assertNull(OptUtils.asNumber(invalid))
            assertFailsWith<IllegalArgumentException> { OptUtils.asNumber(invalid, true, "key") }
        }
        assertEquals("de_DE", OptUtils.locale(mapOf("u:locale" to "de_DE"), null).getName())
    }
}
