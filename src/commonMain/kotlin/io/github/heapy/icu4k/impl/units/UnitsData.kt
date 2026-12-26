// © 2020 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.units

import io.github.heapy.icu4k.impl.*
import io.github.heapy.icu4k.util.ULocale
import io.github.heapy.icu4k.util.UResourceBundle

/** Unit identifiers, dimensions, conversions and regional usage preferences from CLDR. */
open class UnitsData {
    private val conversionRates = ConversionRates()
    private val preferences = UnitPreferences()
    open fun getConversionRates(): ConversionRates = conversionRates
    open fun getUnitPreferences(): UnitPreferences = preferences
    open fun getCategory(unit: MeasureUnitImpl): String =
        categoryOf(unit, getConversionRates().extractCompoundBaseUnit(unit))

    open fun getPreferencesFor(category: String?, usage: String?, locale: ULocale?): Array<UnitPreferences.UnitPreference>? =
        preferences.getPreferencesFor(category, usage, locale, this)

    object Constants {
        const val kAliasOffset = 51200
        const val kSimpleUnitOffset = 512
        const val kPowerPartOffset = 256
        const val kInitialCompoundPartOffset = 192
        const val kCompoundPartOffset = 128
        const val kPrefixOffset = 64
        const val CONVERSION_UNIT_TABLE_NAME = "convertUnits"
        const val UNIT_PREFERENCE_TABLE_NAME = "unitPreferenceData"
        const val CATEGORY_TABLE_NAME = "unitQuantities"
        const val DEFAULT_REGION = "001"
        const val DEFAULT_USAGE = "default"
    }

    companion object {
        private val resource = UResourceBundle.getBundleInstance(ICUData.ICU_BASE_NAME, "units") as ICUResourceBundle
        private val categories = CategoriesSink().also { resource.getAllItemsWithFallback(Constants.CATEGORY_TABLE_NAME, it) }
        private val identifiers = SimpleUnitIdentifiersSink().also { resource.getAllItemsWithFallback(Constants.CONVERSION_UNIT_TABLE_NAME, it) }
        private val aliases = UnitAliases().getAliases()
        fun getSimpleUnits(): Array<String> = identifiers.simpleUnits!!
        fun getCategoryIndexOfSimpleUnit(index: Int): Int = checkedArrayElement(identifiers.simpleUnitCategories!!, index)
        fun getAliases(): List<UnitAliases.Alias> = aliases
        fun getReplacementFromAliasIndex(index: Int): String? = aliases[index].replacement
        internal fun getCategoryNames(): Array<String> = categories.names.toTypedArray()
        internal fun getBaseUnitToCategoryIndex(): Map<String, Int> = categories.indices

        internal fun categoryOf(unit: MeasureUnitImpl, base: MeasureUnitImpl): String {
            base.serialize()
            val indices = categories.indices
            var index = indices[base.getIdentifier()]
            if (index == null) {
                base.takeReciprocal(); base.serialize(); index = indices[base.getIdentifier()]
            }
            // Preserve the source's unconditional reciprocal before simplifying.
            base.takeReciprocal()
            val simplified = base.copyAndSimplify()
            if (index == null) {
                simplified.serialize(); index = indices[simplified.getIdentifier()]
            }
            if (index == null) {
                simplified.takeReciprocal(); simplified.serialize(); index = indices[simplified.getIdentifier()]
            }
            if (index == null) throw IllegalIcuArgumentException("This unit does not has a category" + unit.getIdentifier())
            return categories.names[index]
        }
    }

    object Categories {
        internal val baseUnitToIndex get() = categories.indices
        internal val indexToCategory get() = getCategoryNames()
    }

    class CategoriesSink : UResource.Sink() {
        val indices = HashMap<String, Int>()
        val names = ArrayList<String>()
        override fun put(key: UResource.Key, value: UResource.Value, noFallback: Boolean) {
            val array = value.getArray(); var i = 0
            while (array.getValue(i++, value)) {
                value.getTable().getKeyAndValue(0, key, value)
                indices[key.toString()] = names.size
                names.add(value.toString())
            }
        }
    }
    class SimpleUnitIdentifiersSink : UResource.Sink() {
        var simpleUnits: Array<String>? = null
        var simpleUnitCategories: IntArray? = null
        override fun put(key: UResource.Key, value: UResource.Value, noFallback: Boolean) {
            val table = value.getTable()
            val names = ArrayList<String>(); val indexes = ArrayList<Int?>(); var i = 0
            while (table.getKeyAndValue(i++, key, value)) {
                if (key.toString() == "kilogram") continue
                if (!value.getTable().findValue("target", value)) continue
                val target = value.getString()
                names.add(key.toString()); indexes.add(categories.indices[target])
            }
            simpleUnits = names.toTypedArray()
            simpleUnitCategories = indexes.map { it!! }.toIntArray()
        }
    }
}
