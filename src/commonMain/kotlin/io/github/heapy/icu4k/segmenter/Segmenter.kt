// © 2025 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.segmenter

import io.github.heapy.icu4k.text.BreakIterator
import io.github.heapy.icu4k.text.RuleBasedBreakIterator
import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmStatic

/** The input must remain unchanged while any segments or traversals are in use. */
fun interface Segmenter {
    fun segment(s: CharSequence): Segments
}

class LocalizedSegmenter private constructor(locale: ULocale, type: SegmentationType) : Segmenter {
    enum class SegmentationType { GRAPHEME_CLUSTER, WORD, LINE, SENTENCE }

    private val prototype = when (type) {
        SegmentationType.GRAPHEME_CLUSTER -> BreakIterator.getCharacterInstance(locale)
        SegmentationType.WORD -> BreakIterator.getWordInstance(locale)
        SegmentationType.LINE -> BreakIterator.getLineInstance(locale)
        SegmentationType.SENTENCE -> BreakIterator.getSentenceInstance(locale)
    }

    override fun segment(s: CharSequence): Segments = SegmentsImpl(prototype, s)

    class Builder internal constructor() {
        private var locale = ULocale.ROOT
        private var type: SegmentationType? = null

        fun setLocale(locale: ULocale?): Builder = apply {
            this.locale = requireNotNull(locale) { "locale cannot be set to null." }
        }

        fun setSegmentationType(segmentationType: SegmentationType?): Builder = apply {
            type = requireNotNull(segmentationType) { "segmentationType cannot be set to null." }
        }

        fun build(): Segmenter = LocalizedSegmenter(locale, requireNotNull(type) {
            "segmentationType is null and must be set to a specific value."
        })
    }

    companion object {
        @JvmStatic fun builder(): Builder = Builder()
    }
}

class RuleBasedSegmenter private constructor(private val prototype: BreakIterator) : Segmenter {
    override fun segment(s: CharSequence): Segments = SegmentsImpl(prototype, s)

    class Builder internal constructor() {
        private var prototype: BreakIterator? = null

        fun setRules(rules: String?): Builder = apply {
            requireNotNull(rules) { "rules cannot be set to null." }
            prototype = try {
                RuleBasedBreakIterator(rules)
            } catch (e: RuntimeException) {
                throw IllegalArgumentException(
                    "The provided rule string is invalid or there was an error in creating the RuleBasedSegmenter.", e
                )
            }
        }

        fun build(): Segmenter = RuleBasedSegmenter(requireNotNull(prototype) { "A rule string must be set." })
    }

    companion object {
        @JvmStatic fun builder(): Builder = Builder()
    }
}
