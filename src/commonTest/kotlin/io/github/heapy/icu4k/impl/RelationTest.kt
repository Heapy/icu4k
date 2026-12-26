// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class RelationTest {
    @Test
    fun keyAndValueProjectionsAndInversion() {
        val r = Relation.of<String, Int>()
        assertEquals(1, r.putAll("a", listOf(1, 2, 1)))
        assertEquals(3, r.putAll(listOf("b", "a"), 3))
        assertNull(r.putAll("empty", emptyList()))
        assertEquals(3, r.size())
        assertEquals(listOf(1, 2, 3, 3), r.values(mutableListOf()))
        assertEquals(setOf(1, 2, 3), r.values())
        assertEquals(4, r.keyValueSet().size)
        assertTrue(r.containsKey("empty"))
        assertTrue(r.containsValue(1))
        val inverse = Relation<Int, String>().addAllInverted(r)
        assertEquals(setOf("a", "b"), inverse[3])
        inverse.addAllInverted(mapOf("c" to 3))
        assertEquals(setOf("a", "b", "c"), inverse.removeAll(3))
        assertEquals(setOf("a"), inverse.removeAll(1, 2))
        assertTrue(inverse.isEmpty())
        assertTrue(r.removeAll("a", listOf(1, 2)))
        assertFalse(r.remove("a", 9))
        assertEquals(setOf(3), r.removeAll(listOf("a", "b")))
        assertTrue(r.removeAll("empty")!!.isEmpty())
    }

    @Test
    fun freezeDetachesBorrowedSetsAndCloneRestoresFactory() {
        val values = mutableSetOf(1, 3)
        val map = mutableMapOf("a" to values)
        var created = 0
        val r = Relation(map) { created++; linkedSetOf<Int>() }
        assertSame(r, r.freeze())
        values.clear()
        map.clear()
        assertEquals(setOf(1, 3), r["a"])
        assertFailsWith<UnsupportedOperationException> { r.put("a", 4) }
        assertFailsWith<UnsupportedOperationException> { r.clear() }
        val copy = r.cloneAsThawed()
        assertFalse(copy.isFrozen())
        assertEquals(r, copy)
        copy.put("b", 7)
        assertEquals(2, created)
        assertTrue(copy.removeAll(copy))
        assertTrue(copy.isEmpty())
        assertEquals(setOf(1, 3), r.getAll("a"))
    }
}
