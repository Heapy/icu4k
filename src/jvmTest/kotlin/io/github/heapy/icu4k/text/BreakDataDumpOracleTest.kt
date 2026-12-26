// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")
package io.github.heapy.icu4k.text

import com.ibm.icu.text.RuleBasedBreakIterator as Source
import io.github.heapy.icu4k.impl.ICUData
import io.github.heapy.icu4k.impl.put
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.PrintStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.*

class BreakDataDumpOracleTest {
    @Test fun compareAllStateTablesAndCategoryDumps() {
        for (rule in listOf("char", "word", "word_POSIX", "line", "line_cj", "line_loose", "line_loose_cj",
            "line_normal", "line_normal_cj", "line_phrase_cj", "line_loose_phrase_cj", "line_normal_phrase_cj",
            "sent", "sent_el", "title")) {
            val raw = ICUData.getBytes("brkitr/$rule.brk")!!
            val original = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
            val actual = ByteBuffer.allocateDirect(raw.size).put(raw).flip().asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN)
            val java = Source.getInstanceFromCompiledRules(original)
            val iterator = RuleBasedBreakIterator.getInstanceFromCompiledRules(actual)
            assertEquals(original.position(), actual.position(), rule)
            assertEquals(original.order(), actual.order(), rule)
            val expected = ByteArrayOutputStream()
            java.dump(PrintStream(expected, true, Charsets.UTF_8))
            val output = buildString { iterator.dump(this) }
            assertEquals(expected.toString(Charsets.UTF_8).replace("\r\n", "\n"), output, rule)
            val saved = ByteArrayOutputStream()
            val ported = ByteArrayOutputStream()
            assertEquals(java.fRData.fFTable.put(DataOutputStream(saved)),
                iterator.fRData.fFTable!!.put(DataOutputStream(ported)))
            assertContentEquals(saved.toByteArray(), ported.toByteArray(), rule)
        }
    }

    @Test fun streamCompileAndLoad() {
        val rules = "[a-z]+ {100}; .;"
        val bytes = ByteArrayOutputStream()
        val java = ByteArrayOutputStream()
        Source.compileRules(rules, java)
        RuleBasedBreakIterator.compileRules(rules, bytes)
        assertContentEquals(java.toByteArray(), bytes.toByteArray())
        val result = RuleBasedBreakIterator.getInstanceFromCompiledRules(bytes.toByteArray().inputStream())
        assertEquals(RuleBasedBreakIterator(rules).toString(), result.toString())
    }
}
