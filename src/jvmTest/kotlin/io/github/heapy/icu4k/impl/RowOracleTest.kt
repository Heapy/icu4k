// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.IterableComparator as SourceComparator
import com.ibm.icu.impl.Row as SourceRow
import com.ibm.icu.impl.SortedSetRelation as SourceRelation
import kotlin.test.Test
import kotlin.test.assertEquals

class RowOracleTest {
    @Test
    fun rowOrdersAndHashes() {
        val a = listOf(SourceRow.of(1, "x"), SourceRow.of(2, "x"), SourceRow.of(1, "abc"),
            SourceRow.of(1, "x", null), SourceRow.of(1, "x", "z"), SourceRow.of("z", 1, 2, 3), SourceRow.of(1, 2, 3, 4, 5))
        val b = listOf(Row.of(1, "x"), Row.of(2, "x"), Row.of(1, "abc"),
            Row.of(1, "x", null), Row.of(1, "x", "z"), Row.of("z", 1, 2, 3), Row.of(1, 2, 3, 4, 5))
        for (i in a.indices) {
            assertEquals(a[i].toString(), b[i].toString())
            assertEquals(a[i].hashCode(), b[i].hashCode())
            for (j in a.indices) assertEquals(a[i].compareTo(a[j]), b[i].compareTo(b[j]))
        }
    }

    @Test
    fun everyPairOfFiveElementSubsetsAndEveryOperation() {
        val subsets = (0..31).map { bits -> (0..4).filterTo(sortedSetOf()) { bits and (1 shl it) != 0 } }
        for (a in subsets) for (b in subsets) {
            for (shorter in listOf(false, true)) {
                val source = SourceComparator<Int>(null, shorter)
                val port = IterableComparator<Int>(null, shorter)
                assertEquals(source.compare(a, b), port.compare(a, b))
            }
            for (op in 0..7) {
                assertEquals(SourceRelation.hasRelation(a, op, b), SortedSetRelation.hasRelation(a, op, b))
                assertEquals(SourceRelation.doOperation(a.toSortedSet(), op, b).toList(),
                    SortedSetRelation.doOperation(a.toSortedSet(), op, b).toList())
            }
        }
    }
}
