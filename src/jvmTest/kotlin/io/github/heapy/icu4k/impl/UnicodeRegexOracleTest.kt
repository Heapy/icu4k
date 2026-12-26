// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.UnicodeRegex as Source
import java.util.regex.Pattern
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UnicodeRegexOracleTest {
    @Test
    fun expandsPatternsAndReportsMalformedInput() {
        val patterns = listOf(
            "", "^ab[0-9]+", "a[b-d[xy]]+", "[[a-z]-[aeiou]]", """\Q[[a-z]-[b]]\E[1]""",
            """\\p{Lu}\p{Lu}""", """\p{sc=Latn}+""", """[[:L:]&[:ASCII:]]""",
            """\N{LATIN SMALL LETTER A}""", """[^\p{Nd}]""", "[{ch}a-c]", """[\U00010000-\U0001001F]""",
            "[a-zz]", "[a-", "[b-a]", """\p{NotAProperty}""", "😀[😀😁😂]", """\Q\\E[a-z]""",
        )
        for (regex in patterns) {
            assertEquals(outcome { Source.fix(regex) }, outcome { UnicodeRegex.fix(regex) }, regex)
        }
        assertTrue(UnicodeRegex.compile("[[a-z]-[aeiou]]", Pattern.CASE_INSENSITIVE).matches("B"))
    }

    @Test
    fun lineReadersAndComposedBnf() {
        for (text in listOf("", "hello", "one\n\n", "\n\r\n", "a\r\nb\nc\rd", "안녕\n🌐\r")) {
            val bytes = text.encodeToByteArray()
            val expected = Source.appendLines(mutableListOf(), bytes.inputStream(), null)
            assertEquals(expected, UnicodeRegex.appendLines(mutableListOf(), bytes))
            assertEquals(expected, UnicodeRegex.appendLines(mutableListOf(), bytes.inputStream()))
        }
        val a = Source()
        val b = UnicodeRegex()
        for (bnf in listOf("", "A = B;\nB = [a-z];", "S = AX+A;\nA = a;\nAX = x;", "S = a\n  b;\r\n",
            "A = b\nB = b;", "A = a;\nA = b;", "A=b;\nB=c;", "missing equals", "unclosed = [a]",
            "\ufeffROOT=abc;# test", "X= Y;\nY= X;", "A = B;\nB=C;\nC=D;\nD=[a-z];")) {
            assertEquals(outcome { a.compileBnf(bnf) }, outcome { b.compileBnf(bnf) }, bnf)
        }
    }

    private fun outcome(block: () -> String): String = try { block() } catch (e: IllegalArgumentException) {
        "error: ${e.message}"
    }
}
