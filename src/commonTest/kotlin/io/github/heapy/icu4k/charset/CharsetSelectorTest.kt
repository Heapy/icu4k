package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UnicodeSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CharsetSelectorTest {
    @Test fun preservesOrderAndAliasesAndTakesSnapshots() {
        val names = mutableListOf("ASCII", "latin1", "UTF-8", "US-ASCII", "latin1")
        val excluded = UnicodeSet().add(0x1f600)
        val selector = CharsetSelector(names, excluded)
        val all = names.toList()
        excluded.clear()
        names.clear()
        assertEquals(all, selector.selectForString(""))
        assertEquals(all, selector.selectForString("A😀"))
        assertEquals(listOf("latin1", "UTF-8", "latin1"), selector.selectForString("café"))
        assertEquals(listOf("UTF-8"), selector.selectForString("😀中"))
        // Construct at runtime so JS constant folding cannot replace a lone surrogate with '?'.
        for (unit in intArrayOf(0xd800, 0xdc00, 0xdfff)) {
            val text = charArrayOf(unit.toChar()).concatToString()
            assertEquals(unit, text.single().code)
            assertEquals(emptyList(), selector.selectForString(text))
        }
    }

    @Test fun distinctMaskWordsRemainIndependent() {
        val names = MutableList(65) { "ASCII" }
        names[31] = "latin1"
        names[32] = "UTF-8"
        names[64] = "UTF-16"
        val selector = CharsetSelector(names)
        assertEquals(listOf("latin1", "UTF-8", "UTF-16"), selector.selectForString("é"))
        assertEquals(listOf("UTF-8", "UTF-16"), selector.selectForString("€"))
        assertFailsWith<IllegalArgumentException> { CharsetSelector(names, mappingTypes = 1) }
        assertFailsWith<IllegalArgumentException> { CharsetSelector(names, mappingTypes = 2) }
        assertFailsWith<UnsupportedCharsetException> { CharsetSelector(listOf("nonexistent-icu4k-encoding")) }
    }
}
