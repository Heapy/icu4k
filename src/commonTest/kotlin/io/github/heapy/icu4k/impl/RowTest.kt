// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class RowTest {
    @Test
    fun rowsCompareArityThenColumnsAndFreezeIndependently() {
        val row = Row.of("a", 1, null as String?)
        val copy = row.clone()
        assertNotSame(row, copy)
        assertEquals(row, copy)
        assertTrue(row < copy.set2("b"))
        assertTrue(Row.of(99, 99) < row)
        assertSame(row, row.set0("b").set1(2))
        assertEquals("[b, 2, null]", row.toString())
        assertFailsWith<IndexOutOfBoundsException> { row.get4() }
        assertSame(row.freeze(), row.clone())
        assertFailsWith<UnsupportedOperationException> { row.set1(4) }
        val thawed = row.cloneAsThawed()
        assertFalse(thawed.isFrozen())
        thawed.set2("x")
        assertEquals(null, row.get2())
        assertEquals("x", thawed.get2())
        assertEquals(4, Row.of(1, 2, 3, 4).get3())
        assertEquals(5, Row.of(1, 2, 3, 4, 5).get4())
    }

    @Test
    fun prefixOrderAndElementOrderAreIndependent() {
        val descending = IterableComparator<Int>(reverseOrder(), shorterFirst = false)
        assertTrue(descending.compare(listOf(2), listOf(1, 2)) < 0)
        assertTrue(descending.compare(listOf(2), listOf(2, 1)) > 0)
        assertEquals(1, descending.compare(null, listOf(1)))
        assertEquals(0, IterableComparator.compareIterables<Int>(null, null))
        assertTrue(IterableComparator.compareIterables(listOf(1), listOf(1, 2)) < 0)
    }

    @Test
    fun setOperationsHandleAliasedInputs() {
        for (relation in 0..7) {
            val a = mutableSetOf(1, 2, 3)
            assertSame(a, SortedSetRelation.doOperation(a, relation, a))
            assertEquals(if (relation and 2 == 0) emptySet() else setOf(1, 2, 3), a)
        }
        assertFailsWith<IllegalArgumentException> { SortedSetRelation.hasRelation(setOf(0), 8, emptySet()) }
        assertFailsWith<IllegalArgumentException> { SortedSetRelation.doOperation(mutableSetOf(0), -1, emptySet()) }
    }
}
