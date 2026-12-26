@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.lang

import com.ibm.icu.lang.UScriptRun as Source
import kotlin.random.Random
import kotlin.test.*

class UScriptRunOracleTest {
    @Test fun boundedMixedTextAndDeepPunctuation() {
        val random = Random(378)
        val pieces = listOf("α", "ب", "a", "क", "字", "ב", "𐐀", "あ", "カ", "я", " ", "\u0300", "१", "😎",
            0xd800.toChar().toString(), "(", ")", "[", "]", "{", "}", "「", "」", "‘", "’", "〈", "〉", "«", "»")
        val expected = Source()
        val actual = UScriptRun()
        repeat(900) { index ->
            val text = if (index % 10 == 0) "(".repeat(45) + "abαβ" + ")".repeat(34) + "б"
                else buildString { repeat(random.nextInt(160)) { append(pieces.random(random)) } }
            val start = if (index % 3 == 0) 0 else random.nextInt(text.length + 1)
            val count = if (index % 3 == 0) text.length else random.nextInt(text.length + 1 - start)
            expected.reset(text, start, count)
            actual.reset(text, start, count)
            do {
                val next = expected.next()
                assertEquals(next, actual.next())
                assertEquals(expected.scriptStart, actual.getScriptStart())
                assertEquals(expected.scriptLimit, actual.getScriptLimit())
                assertEquals(expected.scriptCode, actual.getScriptCode())
            } while (next)
        }
    }
}
