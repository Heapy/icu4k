// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import com.ibm.icu.text.PersonName as Icu
import com.ibm.icu.text.SimplePersonName as IcuSimple
import io.github.heapy.icu4k.text.PersonName.FieldModifier
import io.github.heapy.icu4k.text.PersonName.NameField
import kotlin.test.Test
import kotlin.test.assertEquals

class SimplePersonNameOracleTest {
    @Test
    fun compareMatchingAndUnconsumedModifiers() {
        val ref = IcuSimple.builder()
        val local = SimplePersonName.builder()
        for (field in NameField.entries) {
            val jField = Icu.NameField.valueOf(field.name)
            assertEquals(jField.toString(), field.toString())
            assertEquals(field, NameField.forString(field.toString()))
            for (mask in listOf(0, 1, 2, 4, 8, 9, 16, 33, 75)) {
                if (field == NameField.SURNAME && mask == 0) continue
                val mods = FieldModifier.entries.filter { mask and (1 shl it.ordinal) != 0 }
                val value = "$field-$mask"
                ref.addField(jField, mods.map { Icu.FieldModifier.valueOf(it.name) }, value)
                local.addField(field, mods, value)
            }
        }
        val a = ref.build()
        val b = local.build()
        for (field in NameField.entries) for (mask in 0 until (1 shl FieldModifier.entries.size)) {
            val mods = FieldModifier.entries.filterTo(mutableSetOf()) { mask and (1 shl it.ordinal) != 0 }
            val jMods = mods.mapTo(mutableSetOf()) { Icu.FieldModifier.forString(it.toString()) }
            assertEquals(a.getFieldValue(Icu.NameField.valueOf(field.name), jMods), b.getFieldValue(field, mods))
            assertEquals(jMods.map { it.name }.toSet(), mods.map { it.name }.toSet())
        }
    }
}
