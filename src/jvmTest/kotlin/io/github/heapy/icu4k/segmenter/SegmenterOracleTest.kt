// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.segmenter

import com.ibm.icu.segmenter.LocalizedSegmenter as IcuLocalized
import com.ibm.icu.segmenter.RuleBasedSegmenter as IcuRules
import com.ibm.icu.segmenter.Segments as IcuSegments
import com.ibm.icu.util.ULocale as IcuLocale
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals

class SegmenterOracleTest {
    @Test
    fun everyUtf16PositionIncludingInsideSurrogatePairs() {
        for (type in LocalizedSegmenter.SegmentationType.entries) {
            for ((id, s) in listOf(
                "en" to "", "en" to "a\u0301👩🏽‍💻 test. Hi!\r\nYes?", "ja" to "「こんにちは」日本です。",
                "th" to "สวัสดีค่ะ", "de" to "Am 1. Mai! 12.30 Uhr.",
            )) {
                val ref = IcuLocalized.builder().setLocale(IcuLocale(id))
                    .setSegmentationType(IcuLocalized.SegmentationType.valueOf(type.name)).build()
                val seg = LocalizedSegmenter.builder().setLocale(ULocale(id)).setSegmentationType(type).build()
                checkAll(s, ref.segment(s), seg.segment(s))
            }
        }
        val rules = "[a-z]+ {100}; [0-9]+ {200}; .;"
        val text = "abc7🚩4321. xy"
        checkAll(text, IcuRules.builder().setRules(rules).build().segment(text),
            RuleBasedSegmenter.builder().setRules(rules).build().segment(text))
    }

    private fun checkAll(text: String, ref: IcuSegments, local: Segments) {
        assertEquals(ref.subSequences().map { it.toString() }.toList(), local.subSequences().map { it.toString() }.toList())
        assertEquals(ref.boundaries().toArray().toList(), local.boundaries().toList())
        for (i in -1..text.length + 1) {
            val label = "$text at $i"
            assertEquals(ref.boundariesAfter(i).toArray().toList(), local.boundariesAfter(i).toList(), label)
            assertEquals(ref.boundariesBackFrom(i).toArray().toList(), local.boundariesBackFrom(i).toList(), label)
            if (i !in 0..text.length) continue
            assertEquals(ref.isBoundary(i), local.isBoundary(i), label)
            assertEquals(ref.segmentsFrom(i).map { it.start }.toList(), local.segmentsFrom(i).map { it.start }.toList(), label)
            assertEquals(ref.segmentsBefore(i).map { it.limit }.toList(), local.segmentsBefore(i).map { it.limit }.toList(), label)
            if (i < text.length) {
                val a = ref.segmentAt(i)
                val b = local.segmentAt(i)
                assertEquals(Triple(a.start, a.limit, a.ruleStatus), Triple(b.start, b.limit, b.ruleStatus), label)
            }
        }
    }
}
