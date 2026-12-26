// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.text.ParsePosition
import io.github.heapy.icu4k.text.SymbolTable
import io.github.heapy.icu4k.text.UnicodeMatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class UnicodeRegexTest {
    @Test
    fun expandsSetsButPreservesQuotingAndEscapedBrackets() {
        val fixed = UnicodeRegex.fix("""\Q[[:Lu:]]\E\[[[a-f]-[cd]]""")
        assertEquals("""\Q[[:Lu:]]\E\[[abef]""", fixed)
        val pattern = UnicodeRegex.compile("[[a-z]-[aeiou]]+", setOf(RegexOption.IGNORE_CASE))
        assertTrue(pattern.matches("BCD"))
        assertFalse(pattern.matches("AB"))
        assertFailsWith<IllegalArgumentException> { UnicodeRegex.fix("start[a-z") }
    }

    @Test
    fun configuredSymbolsAndGrammar() {
        val symbols = object : SymbolTable {
            override fun lookup(s: String) = if (s == "v") "abc".toCharArray() else null
            override fun lookupMatcher(ch: Int): UnicodeMatcher? = null
            override fun parseReference(text: String, pos: ParsePosition, limit: Int): String? =
                if (pos.index < limit && text[pos.index] == 'v') "v".also { pos.index++ } else null
        }
        val compiler = UnicodeRegex().setSymbolTable(symbols)
        assertSame(symbols, compiler.getSymbolTable())
        assertEquals("[a-c]", compiler.transform("[\$v]"))
        val grammar = "\ufeffROOT = NUM+;\r\nNUM = [0-9]; # decimal"
        assertEquals("[0-9]+", compiler.compileBnf(grammar))
        val copy = compiler.cloneAsThawed()
        copy.setBnfCommentString(null)
        copy.setBnfVariableInfix("::=")
        copy.setBnfLineSeparator("|")
        assertEquals("a#| b", copy.compileBnf(listOf("ROOT ::= a#", " b;")))
        assertEquals("#", compiler.getBnfCommentString())
        assertFailsWith<IllegalArgumentException> { compiler.compileBnf("ROOT = a;\nROOT = b;") }
        assertFailsWith<IllegalArgumentException> { compiler.compileBnf("ROOT = a") }
        assertFailsWith<IllegalArgumentException> { compiler.compileBnf("ROOT=a;\nEXTRA=b;") }
    }

    @Test
    fun appendLinesUsesIcuConvertersAndDropsOnlyTheFinalTerminator() {
        val list = mutableListOf("first")
        assertSame(list, UnicodeRegex.appendLines(list, "one\r\ntwo\n\r".encodeToByteArray()))
        UnicodeRegex.appendLines(list, byteArrayOf(0xe9.toByte(), 0x0a), "ISO-8859-1")
        UnicodeRegex.appendLines(list, byteArrayOf())
        assertEquals(listOf("first", "one", "two", "", "é"), list)
    }
}
