// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.impl.locale.localeReadOnlyMap
import io.github.heapy.icu4k.impl.locale.localeReadOnlySet
import io.github.heapy.icu4k.text.StringTransform
import io.github.heapy.icu4k.text.UTF16
import io.github.heapy.icu4k.text.UnicodeSet
import io.github.heapy.icu4k.text.UnicodeSetIterator
import io.github.heapy.icu4k.util.Freezable

/** A range map over all Unicode code points with a separate table of multi-code-point keys. */
class UnicodeMap<T>() : Freezable<UnicodeMap<T>>, StringTransform, Iterable<String> {
    // Each run includes its start and stops immediately before the next start. The final start is a sentinel.
    private var starts = IntArray(10).also { it[1] = LIMIT }
    private var data = arrayOfNulls<Any>(10)
    private var runs = 1
    private val strings = mutableMapOf<String, T>()
    private val order = linkedSetOf<T>()
    private var frozen = false
    private var errorOnReset = false

    constructor(other: UnicodeMap<T>) : this() { putAll(other) }

    fun clear(): UnicodeMap<T> = apply {
        checkMutable()
        data.fill(null, 0, runs)
        runs = 1
        starts[1] = LIMIT
        strings.clear()
        order.clear()
        errorOnReset = false
    }

    private fun checkMutable() {
        if (frozen) throw UnsupportedOperationException("Attempt to modify locked object")
    }

    override fun isFrozen(): Boolean = frozen
    override fun freeze(): UnicodeMap<T> = apply {
        if (!frozen) {
            values()
            frozen = true
        }
    }

    override fun cloneAsThawed(): UnicodeMap<T> = UnicodeMap<T>().also {
        it.starts = starts.copyOf()
        it.data = data.copyOf()
        it.runs = runs
        it.order.addAll(order)
        it.strings.putAll(strings)
    }

    fun getErrorOnReset(): Boolean = errorOnReset
    fun setErrorOnReset(errorOnReset: Boolean): UnicodeMap<T> = apply {
        checkMutable()
        this.errorOnReset = errorOnReset
    }

    private fun index(cp: Int): Int {
        var lo = 0
        var hi = runs
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (cp < starts[mid]) hi = mid else lo = mid
        }
        return lo
    }

    fun getRangeCount(): Int = runs
    fun getRangeStart(range: Int): Int = starts[range]
    fun getRangeEnd(range: Int): Int = starts[range + 1] - 1
    @Suppress("UNCHECKED_CAST")
    fun getRangeValue(range: Int): T? = data[range] as T?
    fun getNonRangeStrings(): Set<String>? = if (strings.isEmpty()) null else
        localeReadOnlySet(strings.keys.sorted().toCollection(linkedSetOf()))
    fun stringKeys(): Set<String>? = getNonRangeStrings()

    operator fun get(codepoint: Int): T? {
        require(codepoint in 0 until LIMIT) { "Codepoint out of range: $codepoint" }
        return getRangeValue(index(codepoint))
    }

    operator fun get(value: String): T? {
        val cp = UnicodeSet.getSingleCodePoint(value)
        return if (cp == Int.MAX_VALUE) strings[value] else get(cp)
    }

    fun getValue(key: String): T? = get(key)
    fun getValue(key: Int): T? = get(key)
    fun containsKey(key: String): Boolean = get(key) != null
    fun containsKey(key: Int): Boolean = get(key) != null
    fun containsValue(value: T?): Boolean = value != null && value in values()
    fun isEmpty(): Boolean = runs == 1 && data[0] == null && strings.isEmpty()
    fun size(): Int {
        var size = strings.size
        for (i in 0 until runs) if (data[i] != null) size += starts[i + 1] - starts[i]
        return size
    }

    fun put(codepoint: Int, value: T?): UnicodeMap<T> = putAll(codepoint, codepoint, value)

    fun put(string: String, value: T?): UnicodeMap<T> {
        val cp = UnicodeSet.getSingleCodePoint(string)
        if (cp != Int.MAX_VALUE) return put(cp, value)
        checkMutable()
        if (value == null) strings.remove(string) else strings[string] = value
        return this
    }

    fun remove(key: Int): UnicodeMap<T> = put(key, null)
    fun remove(key: String): UnicodeMap<T> = put(key, null)

    fun putAll(startCodePoint: Int, endCodePoint: Int, value: T?): UnicodeMap<T> = apply {
        checkMutable()
        require(startCodePoint in 0 until LIMIT && endCodePoint in 0 until LIMIT) {
            "Codepoint out of range: $startCodePoint..$endCodePoint"
        }
        if (startCodePoint <= endCodePoint) assign(startCodePoint, endCodePoint + 1, value)
    }

    /** Replace a half-open span with one run, retaining up to two fragments and merging equal neighbours. */
    private fun assign(start: Int, limit: Int, value: T?) {
        var first = index(start)
        var last = if (limit <= starts[first + 1]) first else index(limit - 1)
        if (first == last && data[first] == value) return
        if (errorOnReset) for (i in first..last) {
            if (data[i] != null && data[i] != value) {
                val key = Utility.hex(maxOf(start, starts[i]).toLong())
                throw UnsupportedOperationException("Attempt to reset value for $key when that is disallowed. Old: ${data[i]}; New: $value")
            }
        }
        if (value != null) order.add(value)
        if (first > 0 && starts[first] == start && data[first - 1] == value) first--
        if (last + 1 < runs && starts[last + 1] == limit && data[last + 1] == value) last++
        val left = starts[first] < start && data[first] != value
        val right = starts[last + 1] > limit && data[last] != value
        val tail = data[last]
        val pos = if (left) first + 1 else first
        val after = if (right) pos + 2 else pos + 1
        val count = runs + after - (last + 1)
        if (count >= starts.size) {
            starts = starts.copyOf(count * 2)
            data = data.copyOf(starts.size)
        }
        if (after != last + 1) {
            starts.copyInto(starts, after, last + 1, runs + 1)
            data.copyInto(data, after, last + 1, runs)
            if (count < runs) data.fill(null, count, runs)
        }
        if (left) starts[pos] = start
        data[pos] = value
        if (right) {
            starts[pos + 1] = limit
            data[pos + 1] = tail
        }
        runs = count
    }

    fun setMissing(value: T?): UnicodeMap<T> = apply {
        checkMutable()
        if (value == null) return@apply
        var count = 0
        for (i in 0 until runs) {
            val item = data[i] ?: value
            if (count == 0 || data[count - 1] != item) {
                starts[count] = starts[i]
                data[count++] = item
            }
        }
        starts[count] = LIMIT
        data.fill(null, count, runs)
        runs = count
        order.add(value)
    }

    fun putAll(codepoints: UnicodeSet, value: T?): UnicodeMap<T> = apply {
        checkMutable()
        for (i in 0 until codepoints.getRangeCount()) {
            assign(codepoints.getRangeStart(i), codepoints.getRangeEnd(i) + 1, value)
        }
        for (key in codepoints.strings()) put(key, value)
    }

    fun putAll(unicodeMap: UnicodeMap<T>): UnicodeMap<T> = apply {
        checkMutable()
        if (unicodeMap === this) return@apply
        for (i in 0 until unicodeMap.runs) {
            val v = unicodeMap.getRangeValue(i) ?: continue
            assign(unicodeMap.starts[i], unicodeMap.starts[i + 1], v)
        }
        strings.putAll(unicodeMap.strings)
    }

    fun putAllFiltered(prop: UnicodeMap<T>, filter: UnicodeSet): UnicodeMap<T> = apply {
        checkMutable()
        if (prop === this) return@apply
        for (i in 0 until filter.getRangeCount()) {
            val start = filter.getRangeStart(i)
            val limit = filter.getRangeEnd(i) + 1
            var j = prop.index(start)
            while (prop.starts[j] < limit) {
                val value = prop.getRangeValue(j)
                if (value != null) assign(maxOf(start, prop.starts[j]), minOf(limit, prop.starts[j + 1]), value)
                j++
            }
        }
        for (key in filter.strings()) prop.strings[key]?.let { put(key, it) }
    }

    fun putAll(map: Map<String, T?>): UnicodeMap<T> = apply {
        checkMutable()
        for ((key, value) in map) put(key, value)
    }

    fun keySet(value: T?, result: UnicodeSet? = null): UnicodeSet = (result ?: UnicodeSet()).also { keys ->
        for (i in 0 until runs) if (data[i] == value) keys.add(starts[i], starts[i + 1] - 1)
        if (value != null) for ((key, item) in strings) if (item == value) keys.add(key)
    }

    fun keySet(): UnicodeSet = UnicodeSet().also { keys ->
        for (i in 0 until runs) if (data[i] != null) keys.add(starts[i], starts[i + 1] - 1)
        keys.addAll(strings.keys)
    }

    fun getSet(value: T?, result: UnicodeSet? = null): UnicodeSet = keySet(value, result)
    fun values(): Set<T> = values(linkedSetOf())
    fun <U : MutableCollection<in T>> values(result: U): U {
        if (!frozen) {
            val current = mutableSetOf<T>()
            for (i in 0 until runs) getRangeValue(i)?.let { current.add(it) }
            order.retainAll(current)
            for (key in strings.keys.sorted()) order.add(strings.getValue(key))
        }
        result.addAll(order)
        return result
    }

    fun getAvailableValues(): Collection<T> = values()
    fun <U : MutableCollection<in T>> getAvailableValues(result: U): U = values(result)

    override fun transform(source: String): String = buildString {
        var i = 0
        while (i < source.length) {
            val cp = UTF16.charAt(source, i)
            val value = this@UnicodeMap[cp]
            if (value == null) UTF16.append(this, cp) else append(value)
            i += UTF16.getCharCount(cp)
        }
    }

    fun interface Composer<T> {
        fun compose(codePoint: Int, string: String?, a: T?, b: T?): T?
    }

    fun composeWith(other: UnicodeMap<T>, composer: Composer<T>): UnicodeMap<T> = apply {
        checkMutable()
        for (value in other.values()) composeWith(other.keySet(value), value, composer)
    }

    fun composeWith(set: UnicodeSet, value: T?, composer: Composer<T>): UnicodeMap<T> = apply {
        checkMutable()
        val it = UnicodeSetIterator(set)
        while (it.next()) {
            val cp = it.codepoint
            val key = it.string
            val current = if (key == null) get(cp) else get(key)
            val next = composer.compose(cp, key, current, value)
            if (next != current) {
                if (key == null) put(cp, next) else put(key, next)
            }
        }
    }

    fun putAllIn(map: MutableMap<in String, in T>): UnicodeMap<T> = apply { putAllInto(map) }
    fun <U : MutableMap<in String, in T>> putAllInto(map: U): U = map.apply {
        for (entry in entryRanges()) {
            val key = entry.string
            if (key != null) put(key, entry.value)
            else for (cp in entry.codepoint..entry.codepointEnd) put(UTF16.valueOf(cp), entry.value)
        }
    }

    fun <U : MutableMap<in Int, in T>> putAllCodepointsInto(map: U): U = map.apply {
        for (i in 0 until runs) {
            val value = getRangeValue(i) ?: continue
            for (cp in starts[i] until starts[i + 1]) put(cp, value)
        }
    }

    override fun iterator(): Iterator<String> = keySet().iterator()

    fun entrySet(): Iterable<Map.Entry<String, T>> = object : Iterable<Map.Entry<String, T>> {
        override fun iterator(): Iterator<Map.Entry<String, T>> = this@UnicodeMap.asSequence()
            .map { ImmutableEntry(it, checkNotNull(get(it))) }.iterator()
        override fun toString(): String = joinToString("") { "$it " }
    }

    class EntryRange<out T> internal constructor(
        val codepoint: Int,
        val codepointEnd: Int,
        val string: String?,
        val value: T,
    ) {
        override fun toString(): String = buildString {
            if (string != null) append(Utility.hex(string)) else {
                append(Utility.hex(codepoint.toLong()))
                if (codepoint != codepointEnd) append("..").append(Utility.hex(codepointEnd.toLong()))
            }
            append('=').append(value)
        }
    }

    /** Entries are independent snapshots. Code point runs precede sorted strings. */
    fun entryRanges(): Iterable<EntryRange<T>> = sequence<EntryRange<T>> {
        for (i in 0 until runs) {
            val value = getRangeValue(i) ?: continue
            yield(EntryRange(starts[i], starts[i + 1] - 1, null, value))
        }
        for (key in strings.keys.sorted()) yield(EntryRange(-1, -1, key, strings.getValue(key)))
    }.asIterable()

    fun removeAll(set: UnicodeSet): UnicodeMap<T> = putAll(set, null)
    fun retainAll(set: UnicodeSet): UnicodeMap<T> = removeAll(keySet().removeAll(set))
    fun removeAll(reference: UnicodeMap<T>): UnicodeMap<T> = filterMatches(reference, true)
    fun retainAll(reference: UnicodeMap<T>): UnicodeMap<T> = filterMatches(reference, false)

    private fun filterMatches(reference: UnicodeMap<T>, remove: Boolean): UnicodeMap<T> {
        checkMutable()
        val changes = UnicodeSet()
        var j = 0
        for (i in 0 until runs) {
            val value = data[i] ?: continue
            var start = starts[i]
            while (start < starts[i + 1]) {
                while (start >= reference.starts[j + 1]) j++
                val limit = minOf(starts[i + 1], reference.starts[j + 1])
                if ((value == reference.data[j]) == remove) changes.add(start, limit - 1)
                start = limit
            }
        }
        for ((key, value) in strings) if ((value == reference.strings[key]) == remove) changes.add(key)
        return removeAll(changes)
    }

    fun <U : MutableMap<T, UnicodeSet>> addInverseTo(target: U): U {
        for (value in values()) target[value] = keySet(value)
        return target
    }

    fun putAllInverse(source: Map<T, UnicodeSet>): UnicodeMap<T> = apply {
        checkMutable()
        for ((value, keys) in source) putAll(keys, value)
    }

    override fun equals(other: Any?): Boolean {
        if (other === this) return true
        if (other !is UnicodeMap<*> || runs != other.runs || strings != other.strings) return false
        for (i in 0 until runs) if (starts[i] != other.starts[i] || data[i] != other.data[i]) return false
        return true
    }

    override fun hashCode(): Int {
        var hash = runs + 1
        for (i in 0 until runs) hash = 37 * (37 * hash + starts[i]) + data[i].hashCode()
        return if (strings.isEmpty()) hash else 37 * hash + strings.hashCode()
    }

    override fun toString(): String = toString(null)
    fun toString(collected: Comparator<in T>?): String = buildString {
        if (collected == null) {
            for (entry in entryRanges()) {
                val key = entry.string
                if (key != null) append(Utility.hex(key)) else {
                    append(Utility.hex(entry.codepoint.toLong()))
                    if (entry.codepointEnd != entry.codepoint) append('-').append(Utility.hex(entry.codepointEnd.toLong()))
                }
                append('=').append(entry.value).append('\n')
            }
        } else {
            val sorted = values().sortedWith(collected)
            for (i in sorted.indices) {
                val item = sorted[i]
                if (i == 0 || collected.compare(sorted[i - 1], item) != 0) {
                    append(item).append('=').append(keySet(item)).append('\n')
                }
            }
        }
    }

    companion object {
        private const val LIMIT = 0x110000
        fun areEqual(a: Any?, b: Any?): Boolean = a == b
        fun findCommonPrefix(last: String, s: String): Int {
            val n = minOf(last.length, s.length)
            for (i in 0 until n) if (last[i] != s[i]) return i
            return n
        }
        fun <T> freeze(target: Map<T, UnicodeSet>): Map<T, UnicodeSet> {
            for (set in target.values) set.freeze()
            return localeReadOnlyMap(target)
        }
    }
}
