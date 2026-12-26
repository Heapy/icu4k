package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.text.UnicodeSet
import kotlin.test.*

class StringTokenizerTest {
    private fun remaining(tokens: StringTokenizer) = buildList {
        while (tokens.hasMoreElements()) add(tokens.nextElement())
    }

    @Test fun defaultsAndRunsOfDelimiters() {
        assertEquals(listOf("a", "b", "c\u000bd"), remaining(StringTokenizer(" a\tb\r\nc\u000bd\u000c ")))
        val delimiters = UnicodeSet().add(0x1f600).add(','.code)
        val split = StringTokenizer("😀,a😀b,,", delimiters, true)
        assertEquals(listOf("😀", ",", "a", "😀", "b", ",", ","), remaining(split))
        assertFailsWith<NoSuchElementException> { split.nextToken() }
        val runs = StringTokenizer("😀,a😀b,,", "😀,", true, true)
        assertEquals(5, runs.countTokens())
        assertEquals(listOf("😀,", "a", "😀", "b", ",,"), remaining(runs))
    }

    @Test fun replacingDelimitersDiscardsTheRemainingCache() {
        val tokens = StringTokenizer("a,b;c,d;e", ",")
        assertEquals(3, tokens.countTokens())
        assertEquals("a", tokens.nextToken())
        assertEquals(2, tokens.countTokens())
        assertEquals("b", tokens.nextToken(";"))
        assertEquals(2, tokens.countTokens())
        assertEquals("c", tokens.nextToken(UnicodeSet().add(','.code)))
        assertEquals("d;e", tokens.nextToken())
        assertEquals(0, tokens.countTokens())
        assertFalse(tokens.hasMoreTokens())
    }

    @Test fun countedSupplementaryDelimiterUsesIcuUnitOffsets() {
        val tokens = StringTokenizer("A😀B", "😀", true)
        assertEquals(4, tokens.countTokens())
        val result = remaining(tokens)
        assertEquals(listOf(65, 0xd83d, 0xde00, 66), result.map { it.single().code })
    }
}
