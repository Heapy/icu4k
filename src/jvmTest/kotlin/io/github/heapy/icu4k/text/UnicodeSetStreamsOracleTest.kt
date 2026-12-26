// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import com.ibm.icu.text.UnicodeSet as JavaSet
import kotlin.random.Random
import kotlin.test.*

class UnicodeSetStreamsOracleTest {
    @Test fun matchJavaStreamsAndArrays() {
        val random = Random(783)
        repeat(200) {
            val source = JavaSet()
            val set = UnicodeSet()
            repeat(random.nextInt(50)) {
                val start = random.nextInt(0x110000)
                val end = minOf(start + random.nextInt(24), 0x10ffff)
                source.addAll(start, end)
                set.addAll(start, end)
            }
            for (s in listOf("🧑‍🍳", "ch", "qu", "tř", "꙰x")) if (random.nextBoolean()) {
                source.add(s)
                set.add(s)
            }
            assertEquals(source.codePoints().toList(), set.codePoints().toList())
            assertContentEquals(source.codePointStream().toArray(), set.codePointStream().toList().toIntArray())
            assertEquals(source.rangeStream().map { it.codepoint..it.codepointEnd }.toList(),
                set.rangeStream().map { it.codepoint..it.codepointEnd }.toList())
            assertEquals(source.stringStream().toList(), set.stringStream().toList())
            assertEquals(source.stream().toList(), set.stream().toList())
            assertContentEquals(JavaSet.toArray(source), UnicodeSet.toArray(set))
        }
    }
}
