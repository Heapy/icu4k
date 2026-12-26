// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.Relation as Source
import java.util.TreeSet
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RelationOracleTest {
    @Test
    fun randomizedUpdatesInInsertionAndComparatorOrder() {
        val random = Random(783)
        for (sorted in listOf(false, true)) {
            val type = if (sorted) TreeSet::class.java else LinkedHashSet::class.java
            val order = if (sorted) reverseOrder<Int>() else null
            val a = Source.of<String, Int>(linkedMapOf(), type, order)
            val b = Relation.of<String, Int>(linkedMapOf(), type, order)
            repeat(1000) {
                val key = random.nextInt(10).toString()
                val value = random.nextInt(16)
                val values = listOf(value, 16 - value, value + 1)
                when (random.nextInt(6)) {
                    0 -> assertEquals(a.put(key, value), b.put(key, value))
                    1 -> assertEquals(a.putAll(key, values), b.putAll(key, values))
                    2 -> assertEquals(a.remove(key, value), b.remove(key, value))
                    3 -> assertEquals(a.removeAll(key), b.removeAll(key))
                    4 -> assertEquals(a.removeAll(key, values), b.removeAll(key, values))
                    else -> assertEquals(a.putAll(listOf(key, "x"), value), b.putAll(listOf(key, "x"), value))
                }
                assertEquals(a.size(), b.size())
                assertEquals(a.hashCode(), b.hashCode())
                assertEquals(a.keySet().toList(), b.keySet().toList())
                assertEquals(a.keyValueSet().map { it.key to it.value }, b.keyValueSet().map { it.key to it.value })
                assertEquals(a.values().toList(), b.values().toList())
            }
            assertEquals(a.freeze().toString(), b.freeze().toString())
        }
        assertFailsWith<IllegalArgumentException> { Relation.of<Int, String>(null, String::class.java) }
    }
}
