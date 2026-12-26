// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import kotlin.test.*

class UnicodeSetStreamsTest {
    @Test fun lazyTraversalIsRepeatableAndSeparatesStrings() {
        val set = UnicodeSet().addAll(1, 3).add(0x10ffff).add("ab").add("bb")
        val numbers = set.codePoints()
        val stream = set.codePointStream()
        val expected = listOf(1, 2, 3, 0x10ffff)
        assertEquals(expected, stream.toList())
        assertEquals(expected, stream.toList())
        val iterator = numbers.iterator()
        for (cp in expected) assertEquals(cp, iterator.nextInt())
        assertFalse(iterator.hasNext())
        assertFailsWith<NoSuchElementException> { iterator.nextInt() }
        assertEquals(listOf("ab", "bb"), set.stringStream().toList())
        assertEquals(listOf(1..3, 0x10ffff..0x10ffff), set.rangeStream().map { it.codepoint..it.codepointEnd }.toList())
        assertEquals(set.toList(), set.stream().toList())
        assertFalse(UnicodeSet().add("ab").codePoints().iterator().hasNext())
        assertEquals(listOf(0, 1, 2), UnicodeSet(0, 0x10ffff).codePointStream().take(3).toList())
    }

    @Test fun appendToExistingContainers() {
        val set = UnicodeSet("[ab{ch}]").freeze()
        assertContentEquals(arrayOf("a", "b", "ch"), UnicodeSet.toArray(set))
        val data = arrayOfNulls<String>(4)
        assertSame(data, set.addAllTo(data))
        assertContentEquals(arrayOf("a", "b", "ch", null), data)
        val output = mutableListOf("first")
        assertSame(output, set.addAllTo(output))
        assertEquals(listOf("first", "a", "b", "ch"), output)
        assertFailsWith<UnsupportedOperationException> { set.addAll(1, 2) }
    }
}
