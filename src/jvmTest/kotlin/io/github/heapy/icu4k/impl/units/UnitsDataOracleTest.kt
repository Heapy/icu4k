// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.units

import com.ibm.icu.impl.units.MeasureUnitImpl as SourceUnit
import com.ibm.icu.impl.units.UnitsData as SourceData
import kotlin.test.*

class UnitsDataOracleTest {
    @Test fun compareAllBaseCategoriesAndReciprocals() {
        val expected = SourceData()
        val actual = UnitsData()
        for (unit in SourceData.getSimpleUnits() + arrayOf("kilogram", "mile-per-hour", "liter-per-100-kilometer")) {
            for (id in listOf(unit, "per-$unit")) {
                val j = runCatching { expected.getCategory(SourceUnit.forIdentifier(id)) }
                val k = runCatching { actual.getCategory(MeasureUnitImpl.forIdentifier(id)!!) }
                assertEquals(j.getOrNull(), k.getOrNull(), id)
                assertEquals(j.exceptionOrNull()?.message, k.exceptionOrNull()?.message, id)
            }
        }
    }
}
