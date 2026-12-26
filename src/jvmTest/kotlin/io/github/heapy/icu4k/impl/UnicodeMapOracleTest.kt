// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.UnicodeMap as SourceMap
import com.ibm.icu.text.UnicodeSet as SourceSet
import io.github.heapy.icu4k.text.UnicodeSet
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class UnicodeMapOracleTest {
    @Test
    fun randomRangeWritesPreserveCanonicalTransitions() {
        val random = Random(783)
        val a = SourceMap<Int>()
        val b = UnicodeMap<Int>()
        repeat(3000) { step ->
            val start = listOf(0, 0xd7d0, 0x1f600, 0x10ff00)[random.nextInt(4)] + random.nextInt(256)
            val end = minOf(0x10ffff, start + random.nextInt(if (step % 5 == 0) 150 else 5))
            val v = random.nextInt(5).takeIf { it != 0 }
            a.putAll(start, end, v)
            b.putAll(start, end, v)
            if (step % 23 == 0) {
                val key = "x" + random.nextInt(16)
                a.put(key, v)
                b.put(key, v)
            }
            assertEquals(a.rangeCount, b.getRangeCount(), "step $step")
            assertEquals(a.size(), b.size())
            for (i in 0 until a.rangeCount) {
                assertEquals(a.getRangeStart(i), b.getRangeStart(i))
                assertEquals(a.getRangeEnd(i), b.getRangeEnd(i))
                assertEquals(a.getRangeValue(i), b.getRangeValue(i))
            }
            if (step % 101 == 0) {
                assertEquals(a.values().toList(), b.values().toList())
                assertEquals(a.toString(), b.toString())
                assertEquals(a.keySet().toPattern(true), b.keySet().toPattern(true))
            }
        }
    }

    @Test
    fun inverseFilteringIterationAndTransforms() {
        val a = SourceMap<String>()
        val b = UnicodeMap<String>()
        for ((pattern, value) in listOf("[A-Fa-z{ab}{cd}]" to "x", "[a-c😀{dc}]" to "z", "[D-E]" to "y")) {
            a.putAll(SourceSet(pattern), value)
            b.putAll(UnicodeSet(pattern), value)
        }
        val filter = "[C-Zb-e😀{ab}{dc}]"
        val x = SourceMap<String>().putAllFiltered(a, SourceSet(filter))
        val y = UnicodeMap<String>().putAllFiltered(b, UnicodeSet(filter))
        assertEquals(x.toString(), y.toString())
        assertEquals(a.toString(naturalOrder()), b.toString(naturalOrder()))
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(a.entryRanges().map { it.toString() }, b.entryRanges().map { it.toString() })
        assertEquals(a.entrySet().toString(), b.entrySet().toString())
        assertEquals(a.toList(), b.toList())
        assertEquals(a.transform("abXdce😀D"), b.transform("abXdce😀D"))
        assertEquals(a.putAllInto(mutableMapOf()), b.putAllInto(mutableMapOf()))
        assertEquals(a.putAllCodepointsInto(mutableMapOf()), b.putAllCodepointsInto(mutableMapOf()))
        assertEquals(a.removeAll(x).toString(), b.removeAll(y).toString())
    }
}
