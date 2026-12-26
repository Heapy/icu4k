// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

/** Accept the Java constructor protocol when the set implementation is specified by class. */
@Suppress("FunctionName", "UNCHECKED_CAST")
fun <K, V> Relation(
    map: MutableMap<K, MutableSet<V>>?,
    setCreator: Class<*>,
    setComparator: Comparator<V>? = null,
): Relation<K, V> {
    require(Set::class.java.isAssignableFrom(setCreator)) { "Can't create new set" }
    val factory = try {
        if (setComparator == null) {
            val ctor = setCreator.getConstructor()
            val create = { ctor.newInstance() as MutableSet<V> }
            create
        } else {
            val ctor = setCreator.getConstructor(Comparator::class.java)
            val create = { ctor.newInstance(setComparator) as MutableSet<V> }
            create
        }
    } catch (e: ReflectiveOperationException) {
        throw IllegalArgumentException("Can't create new set", e)
    }
    return Relation(map) {
        try {
            factory()
        } catch (e: ReflectiveOperationException) {
            throw IllegalArgumentException("Can't create new set", e)
        }
    }
}

fun <K, V> Relation.Companion.of(
    map: MutableMap<K, MutableSet<V>>?,
    setCreator: Class<*>,
    setComparator: Comparator<V>? = null,
): Relation<K, V> = Relation(map, setCreator, setComparator)
