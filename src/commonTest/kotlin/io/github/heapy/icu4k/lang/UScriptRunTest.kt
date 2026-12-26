@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.lang

import kotlin.test.*

class UScriptRunTest {
    @Test fun leadingMarksPairFixupAndIndependentIterators() {
        val text = " (Latin α) Latin"
        val first = UScriptRun(text)
        val second = UScriptRun("А(あ)Б")
        assertTrue(first.next())
        assertEquals(UScript.LATIN, first.getScriptCode())
        assertEquals(" (Latin ", text.substring(first.getScriptStart(), first.getScriptLimit()))
        assertTrue(second.next())
        assertEquals(UScript.CYRILLIC, second.getScriptCode())
        assertTrue(first.next())
        assertEquals(UScript.GREEK, first.getScriptCode())
        assertTrue(first.next())
        assertEquals(UScript.LATIN, first.getScriptCode())
        assertEquals(") Latin", text.substring(first.getScriptStart(), first.getScriptLimit()))
        assertFalse(first.next())
        assertTrue(second.next())
        assertEquals(UScript.HIRAGANA, second.getScriptCode())
        assertTrue(second.next())
        assertEquals(UScript.CYRILLIC, second.getScriptCode())
    }

    @Test fun resetPreservesSourceAndUsesAbsoluteUtf16Offsets() {
        val source = "a𐐀𐐁βb".toCharArray()
        val runs = UScriptRun(source, 1, 5)
        assertEquals(UScript.INVALID_CODE, runs.getScriptCode())
        assertTrue(runs.next())
        assertEquals(UScript.DESERET, runs.getScriptCode())
        assertEquals(1, runs.getScriptStart())
        assertEquals(5, runs.getScriptLimit())
        assertTrue(runs.next())
        assertEquals(6, runs.getScriptLimit())
        source[5] = 'ж'
        runs.reset(5, 1)
        assertTrue(runs.next())
        assertEquals(UScript.CYRILLIC, runs.getScriptCode())
        runs.reset(null as String?)
        assertFalse(runs.next())
        assertFailsWith<IllegalArgumentException> { runs.reset(0, 1) }
        assertFailsWith<IllegalArgumentException> { runs.reset(Int.MAX_VALUE, Int.MAX_VALUE) }
    }
}
