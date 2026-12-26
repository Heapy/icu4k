// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import com.ibm.icu.impl.ValidIdentifiers as Source
import io.github.heapy.icu4k.impl.ValidIdentifiers.Datasubtype
import io.github.heapy.icu4k.impl.ValidIdentifiers.Datatype
import kotlin.test.Test
import kotlin.test.assertEquals

class ValidIdentifiersOracleTest {
    @Test
    fun everyExpandedValidityEntry() {
        val expected = Source.getData()
        val actual = ValidIdentifiers.getData()
        assertEquals(expected.keys.map { it.name }.toSet(), actual.keys.map { it.name }.toSet())
        for ((key, data) in expected) {
            val type = Datatype.valueOf(key.name)
            val port = actual.getValue(type)
            assertEquals(data.keys.map { it.name }.toSet(), port.keys.map { it.name }.toSet())
            for ((status, source) in data) {
                val subtype = Datasubtype.valueOf(status.name)
                val entry = port.getValue(subtype)
                assertEquals(source.regularData, entry.regularData, "$key/$status")
                assertEquals(source.subdivisionData, entry.subdivisionData, "$key/$status")
                val allowed = setOf(subtype)
                for (id in source.regularData.orEmpty()) {
                    assertEquals(subtype, ValidIdentifiers.isValid(type, allowed, id.uppercase()))
                }
                for ((region, parts) in source.subdivisionData.orEmpty()) for (part in parts) {
                    assertEquals(subtype, ValidIdentifiers.isValid(type, allowed, region, part))
                }
            }
        }
        assertEquals(15976, actual.values.sumOf { it.values.sumOf { data ->
            data.regularData?.size ?: data.subdivisionData!!.values.sumOf { it.size }
        } })
    }
}
