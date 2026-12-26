// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.text.UnicodeSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class UnicodeMapTest {
    @Test
    fun fullRangeSplitsRejoinsAndFillsHoles() {
        val map = UnicodeMap<String>().putAll(0, 0x10ffff, "all")
        assertEquals(1, map.getRangeCount())
        assertEquals(0x110000, map.size())
        map.remove(0).remove(0x10ffff).putAll(2, 4, "group")
        assertEquals(5, map.getRangeCount())
        assertEquals(0x110000 - 2, map.size())
        assertNull(map[0])
        assertEquals("group", map[3])
        map.setMissing("all").putAll(2, 4, "all")
        assertEquals(1, map.getRangeCount())
        assertEquals(0x10ffff, map.getRangeEnd(0))
        assertEquals(setOf("all"), map.values())
        map.putAll(0, 0x10ffff, null)
        assertTrue(map.isEmpty())
        assertTrue(map.values().isEmpty())
        assertFailsWith<IllegalArgumentException> { map.put(-1, "x") }
        assertFailsWith<IllegalArgumentException> { map[0x110000] }
    }

    @Test
    fun separateStringKeysAndMixedIteration() {
        val map = UnicodeMap<String>().putAll(65, 67, "abc").put("😀", "d").put("zz", "z").put("aa", "a")
        assertEquals(6, map.size())
        assertEquals("d", map[0x1f600])
        assertEquals("abcaad", map.transform("Aaa😀"))
        assertEquals(listOf("A", "B", "C", "😀", "aa", "zz"), map.toList())
        val it = UnicodeMapIterator(map)
        assertTrue(it.next())
        assertEquals("A", it.getString())
        assertTrue(it.nextRange())
        assertEquals(66, it.codepoint)
        assertEquals(67, it.codepointEnd)
        assertTrue(it.nextRange())
        assertEquals("😀", it.getString())
        for ((key, expected) in mapOf("aa" to "a", "zz" to "z")) {
            assertTrue(it.next())
            assertEquals(UnicodeMapIterator.IS_STRING, it.codepoint)
            assertEquals(key, it.getString())
            assertEquals(expected, it.value)
        }
        assertFalse(it.next())
        assertTrue(it.reset().nextRange())
        assertNull(it.string)
        assertEquals(67, it.codepointEnd)
        it.reset(UnicodeMap())
        assertFalse(it.nextRange())
        assertEquals(listOf("0041..0043=abc", "1F600=d", "0061,0061=a", "007A,007A=z"),
            map.entryRanges().toList().map { entry -> entry.toString() })
        assertEquals("A=abc B=abc C=abc 😀=d aa=a zz=z ", map.entrySet().toString())
    }

    @Test
    fun frozenMapsAndCopiesIncludeStrings() {
        val a = UnicodeMap<String>().put("xy", "x")
        val b = UnicodeMap<String>().put("xy", "y")
        assertNotEquals(a, b)
        assertNotEquals(a, UnicodeMap())
        a.freeze()
        assertTrue(a.isFrozen())
        assertFailsWith<UnsupportedOperationException> { a.setMissing("z") }
        assertFailsWith<UnsupportedOperationException> { a.putAll(b) }
        assertFailsWith<UnsupportedOperationException> { a.setErrorOnReset(true) }
        assertFailsWith<UnsupportedOperationException> { a.clear() }
        val copy = a.cloneAsThawed()
        assertFalse(copy.isFrozen())
        assertEquals(a, copy)
        copy.remove("xy")
        assertEquals(UnicodeMap<String>().hashCode(), copy.hashCode())
        assertEquals("x", a["xy"])
        assertNull(copy.getNonRangeStrings())
        copy.put(5, "old").setErrorOnReset(true)
        assertFailsWith<UnsupportedOperationException> { copy.putAll(1, 10, "new") }
        assertEquals(mapOf(5 to "old"), copy.putAllCodepointsInto(mutableMapOf()))
        assertEquals(mapOf("\u0005" to "old"), copy.putAllInto(mutableMapOf()))
    }

    @Test
    fun inverseCompositionAndRemovalRespectBothKeyAndValue() {
        val a = UnicodeMap<Int>().putAll(0, 10, 4).put("ab", 3)
        val b = UnicodeMap<Int>().putAll(5, 15, 4).put("ab", 2)
        assertEquals(UnicodeMap<Int>().putAll(5, 10, 4), UnicodeMap(a).retainAll(b))
        assertEquals(UnicodeMap<Int>().putAll(0, 4, 4).put("ab", 3), UnicodeMap(a).removeAll(b))
        val filter = UnicodeSet().add(7, 9).add("ab")
        val c = UnicodeMap<Int>().putAllFiltered(a, filter)
        assertEquals(c, UnicodeMap(a).retainAll(filter))
        c.composeWith(b) { cp, key, left, right ->
            if (cp == -1) assertEquals("ab", key) else assertNull(key)
            (left ?: 0) + (right ?: 0)
        }
        assertEquals(5, c["ab"])
        assertEquals(8, c[7])
        val inverse = UnicodeMap.freeze(c.addInverseTo(mutableMapOf()))
        assertTrue(inverse.values.all { it.isFrozen() })
        assertEquals(c, UnicodeMap<Int>().putAllInverse(inverse))
        val keys = UnicodeSet().add(100)
        assertSame(keys, c.keySet(8, keys))
        assertEquals(UnicodeSet().add(7, 9).add(100), keys)
        assertEquals(3, UnicodeMap.findCommonPrefix("😀ax", "😀ay"))
    }
}
