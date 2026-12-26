// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.segmenter

import io.github.heapy.icu4k.segmenter.LocalizedSegmenter.SegmentationType
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SegmenterTest {
    @Test
    fun clustersUseUtf16OffsetsInBothDirections() {
        val segmenter = LocalizedSegmenter.builder().setSegmentationType(SegmentationType.GRAPHEME_CLUSTER).build()
        val s = segmenter.segment(StringBuilder("a\u0301🙃Z"))
        assertEquals(listOf(0, 2, 4, 5), s.boundaries().toList())
        assertEquals(listOf(4, 2, 0), s.boundariesBackFrom(4).toList())
        assertEquals(listOf(4, 5), s.boundariesAfter(2).toList())
        assertEquals("🙃", s.segmentAt(3).getSubSequence().toString())
        assertEquals(listOf("🙃", "Z"), s.segmentsFrom(3).map { it.getSubSequence().toString() }.toList())
        assertEquals(listOf(0), s.segmentsBefore(3).map { it.start }.toList())
        assertFalse(s.isBoundary(3))
        assertTrue(s.isBoundary(5))
        assertFailsWith<IndexOutOfBoundsException> { s.segmentAt(-1) }
        assertFailsWith<IndexOutOfBoundsException> { s.segmentAt(5) }
        assertFailsWith<IndexOutOfBoundsException> { s.isBoundary(6) }
        val empty = segmenter.segment("")
        assertEquals(listOf(0), empty.boundaries().toList())
        assertTrue(empty.segments().none())
    }

    @Test
    fun iteratorsRemainIndependentAcrossInputs() {
        val segmenter = LocalizedSegmenter.builder().setLocale(ULocale("en"))
            .setSegmentationType(SegmentationType.WORD).build()
        val words = segmenter.segment("Hello, world!").subSequences()
        val a = words.iterator()
        assertEquals("Hello", a.next().toString())
        assertEquals(listOf(0, 3), segmenter.segment("new").boundaries().toList())
        val expected = listOf("Hello", ",", " ", "world", "!")
        assertEquals(expected, words.map { it.toString() }.toList())
        assertEquals(expected.drop(1), a.asSequence().map { it.toString() }.toList())
    }

    @Test
    fun ruleAndBuilderValidation() {
        assertFailsWith<IllegalArgumentException> { LocalizedSegmenter.builder().build() }
        assertFailsWith<IllegalArgumentException> { LocalizedSegmenter.builder().setLocale(null) }
        assertFailsWith<IllegalArgumentException> { LocalizedSegmenter.builder().setSegmentationType(null) }
        assertFailsWith<IllegalArgumentException> { RuleBasedSegmenter.builder().build() }
        assertFailsWith<IllegalArgumentException> { RuleBasedSegmenter.builder().setRules(null) }
        val builder = RuleBasedSegmenter.builder().setRules("[0-9]+ {200}; .;")
        assertFailsWith<IllegalArgumentException> { builder.setRules("[a-") }
        val s = builder.build().segment("012x4")
        assertEquals(listOf("012", "x", "4"), s.subSequences().map { it.toString() }.toList())
        assertEquals(listOf(0, 0, 0), s.segments().map { it.ruleStatus }.toList())
    }
}
