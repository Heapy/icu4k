// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmStatic

/** Supplies name fields and consumes modifiers for which a value is already available. */
interface PersonName {
    enum class NameField(private val label: String) {
        TITLE("title"), GIVEN("given"), GIVEN2("given2"), SURNAME("surname"), SURNAME2("surname2"),
        GENERATION("generation"), CREDENTIALS("credentials");

        override fun toString(): String = label

        companion object {
            @JvmStatic fun forString(name: String): NameField = entries.firstOrNull { it.label == name }
                ?: throw IllegalArgumentException("Invalid field name $name")
        }
    }

    enum class FieldModifier(private val label: String) {
        INFORMAL("informal"), PREFIX("prefix"), CORE("core"), INITIAL("initial"), MONOGRAM("monogram"),
        ALL_CAPS("allCaps"), RETAIN("retain"), INITIAL_CAP("initialCap"), GENITIVE("genitive"), VOCATIVE("vocative");

        override fun toString(): String = label

        companion object {
            @JvmStatic fun forString(name: String): FieldModifier = entries.firstOrNull { it.label == name }
                ?: throw IllegalArgumentException("Invalid modifier name $name")
        }
    }

    enum class PreferredOrder { DEFAULT, GIVEN_FIRST, SURNAME_FIRST }

    fun getNameLocale(): ULocale?
    fun getPreferredOrder(): PreferredOrder
    fun getFieldValue(identifier: NameField, modifiers: MutableSet<FieldModifier>): String?
}
