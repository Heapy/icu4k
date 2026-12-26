// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.text.PersonName.FieldModifier
import io.github.heapy.icu4k.text.PersonName.NameField
import io.github.heapy.icu4k.text.PersonName.PreferredOrder
import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmStatic

/** Immutable name with optional inflected forms and explicit surname parts. */
class SimplePersonName private constructor(
    private val locale: ULocale?,
    private val order: PreferredOrder,
    private val fields: Map<String, String>,
) : PersonName {
    class Builder internal constructor() {
        private var locale: ULocale? = null
        private var order = PreferredOrder.DEFAULT
        private val fields = mutableMapOf<String, String>()

        fun setLocale(locale: ULocale?): Builder = apply { this.locale = locale }
        fun setPreferredOrder(preferredOrder: PreferredOrder): Builder = apply { order = preferredOrder }
        fun addField(field: NameField, modifiers: Collection<FieldModifier>?, value: String): Builder = apply {
            fields[key(field, modifiers.orEmpty())] = value
        }

        fun build(): SimplePersonName {
            if ("surname" !in fields) {
                val parts = listOfNotNull(fields["surname-prefix"], fields["surname-core"])
                if (parts.isNotEmpty()) fields["surname"] = parts.joinToString(" ")
            }
            return SimplePersonName(locale, order, fields.toMap())
        }
    }

    override fun getNameLocale(): ULocale? = locale
    override fun getPreferredOrder(): PreferredOrder = order

    override fun getFieldValue(identifier: NameField, modifiers: MutableSet<FieldModifier>): String? {
        val base = identifier.toString()
        fields[key(identifier, modifiers)]?.let {
            modifiers.clear()
            return it
        }
        val fallback = fields[base] ?: return null
        if (modifiers.size == 1) return fallback
        var winner = base
        var matched = emptyList<FieldModifier>()
        for (candidate in fields.keys) {
            if (!candidate.startsWith(base)) continue
            val subset = candidate.split('-').drop(1).map { FieldModifier.forString(it) }
            if (modifiers.containsAll(subset) &&
                (subset.size > matched.size || subset.size == matched.size && candidate < winner)) {
                winner = candidate
                matched = subset
            }
        }
        modifiers.removeAll(matched)
        return fields[winner]
    }

    override fun toString(): String = fields.entries.joinToString(",") { it.key + "=" + it.value } + ",locale=" + locale

    companion object {
        @JvmStatic fun builder(): Builder = Builder()

        private fun key(field: NameField, modifiers: Collection<FieldModifier>): String {
            if (modifiers.isEmpty()) return field.toString()
            if (modifiers.size == 1) return "$field-" + modifiers.first()
            return modifiers.map { it.toString() }.distinct().sorted().joinToString("-", "$field-")
        }
    }
}
