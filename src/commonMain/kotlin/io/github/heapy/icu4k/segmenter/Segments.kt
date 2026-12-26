// © 2025 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.segmenter

import io.github.heapy.icu4k.text.BreakIterator
import io.github.heapy.icu4k.text.BreakIterator.Companion.DONE
import kotlin.jvm.JvmField

/** A half-open UTF-16 range into the original input. */
class Segment internal constructor(
    @JvmField val start: Int,
    @JvmField val limit: Int,
    private val source: CharSequence,
) {
    // The draft ICU 78 API reserves this field and always returns zero.
    @JvmField val ruleStatus: Int = 0

    fun getSubSequence(): CharSequence = source.subSequence(start, limit)
}

/** Lazy, repeatable sequences. Each traversal has its own break iterator. */
interface Segments {
    enum class IterationDirection { FORWARDS, BACKWARDS }

    fun subSequences(): Sequence<CharSequence> = segments().map(Segment::getSubSequence)
    fun segmentAt(i: Int): Segment
    fun segments(): Sequence<Segment> = segmentsFrom(0)
    fun segmentsFrom(i: Int): Sequence<Segment>
    fun segmentsBefore(i: Int): Sequence<Segment>
    fun isBoundary(i: Int): Boolean
    fun boundaries(): Sequence<Int> = boundariesAfter(-1)
    fun boundariesAfter(i: Int): Sequence<Int>
    fun boundariesBackFrom(i: Int): Sequence<Int>
}

internal class SegmentsImpl(prototype: BreakIterator, private val source: CharSequence) : Segments {
    private val cursor = prototype.clone().apply { setText(source) }

    override fun segmentAt(i: Int): Segment {
        if (i !in source.indices) throw IndexOutOfBoundsException(i.toString())
        val it = cursor.clone()
        if (it.isBoundary(i)) return Segment(i, it.next(), source)
        val limit = it.current()
        return Segment(it.previous(), limit, source)
    }

    override fun isBoundary(i: Int): Boolean = cursor.clone().isBoundary(i)

    override fun segmentsFrom(i: Int): Sequence<Segment> {
        if (i !in 0..source.length) throw IndexOutOfBoundsException(i.toString())
        return sequence {
            val it = cursor.clone()
            var start = if (it.isBoundary(i)) i else it.previous()
            while (true) {
                val limit = it.next()
                if (limit == DONE) break
                yield(Segment(start, limit, source))
                start = limit
            }
        }
    }

    override fun segmentsBefore(i: Int): Sequence<Segment> {
        if (i !in 0..source.length) throw IndexOutOfBoundsException(i.toString())
        return sequence {
            val it = cursor.clone()
            var limit = if (it.isBoundary(i)) it.current() else it.previous()
            while (true) {
                val start = it.previous()
                if (start == DONE) break
                yield(Segment(start, limit, source))
                limit = start
            }
        }
    }

    override fun boundariesAfter(i: Int): Sequence<Int> = sequence {
        val it = cursor.clone()
        var boundary = it.following(i)
        while (boundary != DONE) {
            yield(boundary)
            boundary = it.next()
        }
    }

    override fun boundariesBackFrom(i: Int): Sequence<Int> = sequence {
        val it = cursor.clone()
        var boundary = when {
            i == 0 -> it.first()
            i == source.length -> it.last()
            i in source.indices && it.isBoundary(i) -> i
            else -> it.preceding(i)
        }
        while (boundary != DONE) {
            yield(boundary)
            boundary = it.previous()
        }
    }
}
