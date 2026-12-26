// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2002-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.util.Freezable

/** A map from keys to sets. The factory supplies a fresh value set for each new key. */
class Relation<K, V>(
    map: MutableMap<K, MutableSet<V>>? = null,
    private val setCreator: () -> MutableSet<V> = { linkedSetOf() },
) : Freezable<Relation<K, V>> {
    private var mutable: MutableMap<K, MutableSet<V>>? = map ?: linkedMapOf()
    private var data: Map<K, Set<V>> = mutable!!

    private fun writable(): MutableMap<K, MutableSet<V>> =
        mutable ?: throw UnsupportedOperationException("Attempt to modify frozen relation")

    fun clear() = writable().clear()
    fun containsKey(key: K): Boolean = data.containsKey(key)
    fun containsValue(value: V): Boolean = data.values.any { value in it }
    operator fun get(key: K): Set<V>? = data[key]
    fun getAll(key: K): Set<V>? = data[key]
    fun isEmpty(): Boolean = data.isEmpty()
    fun size(): Int = data.size
    fun keySet(): Set<K> = data.keys
    fun keyValuesSet(): Set<Map.Entry<K, Set<V>>> = data.entries
    fun entrySet(): Set<Map.Entry<K, V>> = keyValueSet()
    fun keyValueSet(): Set<Map.Entry<K, V>> = buildSet {
        for ((key, items) in data) for (value in items) add(ImmutableEntry(key, value))
    }

    fun put(key: K, value: V): V {
        writable().getOrPut(key, setCreator).add(value)
        return value
    }

    fun putAll(key: K, values: Collection<V>): V? {
        writable().getOrPut(key, setCreator).addAll(values)
        return values.firstOrNull()
    }

    fun putAll(keys: Collection<K>, value: V): V? {
        var result: V? = null
        for (key in keys) result = put(key, value)
        return result
    }

    fun putAll(source: Map<out K, V>) {
        for ((key, value) in source) put(key, value)
    }

    fun putAll(source: Relation<out K, out V>) {
        for ((key, items) in source.keyValuesSet()) for (value in items) put(key, value)
    }

    fun removeAll(key: K): Set<V>? = writable().remove(key)
    fun remove(key: K, value: V): Boolean {
        val map = writable()
        val set = map[key] ?: return false
        val removed = set.remove(value)
        if (set.isEmpty()) map.remove(key)
        return removed
    }

    fun removeAll(toBeRemoved: Relation<K, V>): Boolean {
        var changed = false
        for ((key, value) in toBeRemoved.keyValueSet()) if (remove(key, value)) changed = true
        return changed
    }

    fun removeAll(key: K, toBeRemoved: Iterable<V>): Boolean {
        val set = writable()[key] ?: return false
        if (set === toBeRemoved) return removeAll(key)?.isNotEmpty() == true
        var result = false
        for (value in toBeRemoved) if (remove(key, value)) result = true
        return result
    }

    fun removeAll(vararg keys: K): Set<V> = removeAll(keys.asList())
    fun removeAll(toBeRemoved: Collection<K>): Set<V> {
        val map = writable()
        val result = linkedSetOf<V>()
        for (key in toBeRemoved.toList()) map.remove(key)?.let(result::addAll)
        return result
    }

    fun values(): Set<V> = values(linkedSetOf())
    fun <C : MutableCollection<in V>> values(result: C): C {
        for (set in data.values) result.addAll(set)
        return result
    }

    fun addAllInverted(source: Relation<V, K>): Relation<K, V> = apply {
        for ((value, key) in source.keyValueSet()) put(key, value)
    }

    fun addAllInverted(source: Map<V, K>): Relation<K, V> = apply {
        for ((value, key) in source) put(key, value)
    }

    override fun isFrozen(): Boolean = mutable == null

    /** Detach all borrowed mutable collections before publishing a frozen relation. */
    override fun freeze(): Relation<K, V> = apply {
        if (mutable != null) {
            data = buildMap(data.size) {
                for ((key, values) in data) put(key, buildSet(values.size) { addAll(values) })
            }
            mutable = null
        }
    }

    override fun cloneAsThawed(): Relation<K, V> = Relation<K, V>(null, setCreator).also { copy ->
        for ((key, items) in data) copy.putAll(key, items)
    }

    override fun equals(other: Any?) = other is Relation<*, *> && data == other.data
    override fun hashCode() = data.hashCode()
    override fun toString() = data.toString()

    companion object {
        fun <K, V> of(
            map: MutableMap<K, MutableSet<V>>? = null,
            setCreator: () -> MutableSet<V> = { linkedSetOf() },
        ): Relation<K, V> = Relation(map, setCreator)
    }
}
