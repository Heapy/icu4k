@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.util

import com.ibm.icu.util.StringTokenizer as Source
import com.ibm.icu.text.UnicodeSet as SourceSet
import io.github.heapy.icu4k.text.UnicodeSet
import kotlin.random.Random
import kotlin.test.*

class StringTokenizerOracleTest {
    @Test fun delimiterReplacementAndCountsMatchEnumeration() {
        val random = Random(21)
        val samples = listOf("a", "\t", "☃", "😀", "😀", ",", ";", " ", "あ", 0xdfff.toChar().toString())
        val delimiters = listOf("", "😀", "☃", ",;", " \t", "☃😀あ", "a", "あ,", null)
        repeat(500) { run ->
            val text = buildString { repeat(random.nextInt(260)) { append(samples.random(random)) } }
            val delim = delimiters.random(random)
            val keep = random.nextBoolean()
            val coalesce = random.nextBoolean()
            val left = Source(text, delim, keep, coalesce)
            val right = StringTokenizer(text, delim, keep, coalesce)
            while (left.hasMoreTokens()) {
                assertTrue(right.hasMoreElements())
                if (random.nextBoolean()) assertEquals(left.countTokens(), right.countTokens(), "run $run")
                val next = delimiters.random(random)
                when (random.nextInt(6)) {
                    0 -> {
                        assertEquals(runCatching { left.nextToken(next) }.getOrNull(),
                            runCatching { right.nextToken(next) }.getOrNull(), "run $run")
                    }
                    1 -> {
                        val a = SourceSet().addAll(next.orEmpty())
                        val b = UnicodeSet().addAll(next.orEmpty())
                        assertEquals(runCatching { left.nextToken(a) }.getOrNull(),
                            runCatching { right.nextToken(b) }.getOrNull(), "run $run")
                    }
                    else -> assertEquals(left.nextElement(), right.nextElement(), "run $run")
                }
            }
            assertFalse(right.hasMoreTokens())
            assertEquals(left.countTokens(), right.countTokens())
            assertFailsWith<NoSuchElementException> { right.nextToken() }
        }
    }

    @Test fun largeCacheAndMutableDelimiterSet() {
        val text = "1,2;3😀".repeat(220)
        val a = SourceSet().add(','.code)
        val b = UnicodeSet().add(','.code)
        val left = Source(text, a)
        val right = StringTokenizer(text, b)
        a.add(';'.code)
        b.add(';'.code)
        assertEquals(left.nextToken(), right.nextToken())
        assertEquals(left.countTokens(), right.countTokens())
        a.clear()
        b.clear()
        while (left.hasMoreElements()) assertEquals(left.nextToken(), right.nextToken())
        assertFalse(right.hasMoreElements())
    }
}
