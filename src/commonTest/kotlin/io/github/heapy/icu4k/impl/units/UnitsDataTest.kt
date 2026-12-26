// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.units

import io.github.heapy.icu4k.impl.number.MicroProps
import io.github.heapy.icu4k.impl.number.MicroPropsMutator
import io.github.heapy.icu4k.util.ULocale
import kotlin.test.*

class UnitsDataTest {
    @Test fun categoriesAndPreferencesUseOneDataInstance() {
        val data = UnitsData()
        assertSame(data.getConversionRates(), data.getConversionRates())
        val speed = MeasureUnitImpl.forIdentifier("mile-per-hour")!!
        assertEquals("speed", data.getCategory(speed))
        assertEquals("MeasureUnitImpl [mile-per-hour]", speed.toString())
        assertSame(data.getUnitPreferences().getPreferencesFor("speed", "road", ULocale.US, data),
            data.getPreferencesFor("speed", "road", ULocale.US))
        assertEquals("fahrenheit", data.getPreferencesFor("temperature", "weather", ULocale("fr@mu=fahrenhe"))!!.first().getUnit())
        val micros = MicroProps(false)
        val mutator = MicroPropsMutator<String> { props, name -> props.nsName = name }
        mutator.mutateMicros(micros, "latn")
        assertEquals("latn", micros.nsName)
    }
}
