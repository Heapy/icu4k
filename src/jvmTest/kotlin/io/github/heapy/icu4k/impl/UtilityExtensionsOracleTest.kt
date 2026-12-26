// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.UtilityExtensions as JavaUtility
import com.ibm.icu.text.ReplaceableString as JavaString
import com.ibm.icu.text.Transliterator.Position as JavaPosition
import io.github.heapy.icu4k.text.Replaceable
import io.github.heapy.icu4k.text.ReplaceableString
import io.github.heapy.icu4k.text.Transliterator.Position
import kotlin.test.*

class UtilityExtensionsOracleTest {
    @Test fun compareValidAndInvalidUtf16Positions() {
        val source = "e𐐀\u0301\nΩ"
        val java = JavaString(source)
        val kotlin: Replaceable = ReplaceableString(source)
        val indices = -1..source.length + 1
        for (c in indices) for (s in indices) for (l in indices) for (e in indices) {
            val pos = JavaPosition(c, e, s, l)
            val actual = Position(c, e, s, l)
            assertEquals(JavaUtility.formatInput(java, pos), UtilityExtensions.formatInput(kotlin, actual))
            assertEquals(JavaUtility.formatInput(StringBuilder("!"), java, pos).toString(),
                UtilityExtensions.formatInput(StringBuilder("!"), kotlin, actual).toString())
        }
    }

    @Test fun compareQuoteBuffers() {
        for (escape in listOf(false, true)) for (literal in listOf(true, false)) {
            val text = "a Ω {b}🚂'x'\n"
            val j = StringBuilder()
            val jq = StringBuilder()
            val k = StringBuilder()
            val kq = StringBuilder()
            JavaUtility.appendToRule(j, text, literal, escape, jq)
            UtilityExtensions.appendToRule(k, text, literal, escape, kq)
            JavaUtility.appendToRule(j, com.ibm.icu.text.UnicodeSet("[A-Z]"), escape, jq)
            UtilityExtensions.appendToRule(k, io.github.heapy.icu4k.text.UnicodeSet("[A-Z]"), escape, kq)
            assertEquals(j.toString(), k.toString())
            assertEquals(jq.toString(), kq.toString())
        }
    }
}
