// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.personname.PersonNameFormatterImpl
import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmStatic

/** Formats a person's name with locale data, preferred order and available field variants. */
class PersonNameFormatter private constructor(private val impl: PersonNameFormatterImpl) {
    enum class Length { LONG, MEDIUM, SHORT, DEFAULT }
    enum class Usage { ADDRESSING, REFERRING, MONOGRAM }
    enum class Formality { FORMAL, INFORMAL, DEFAULT }
    enum class DisplayOrder { DEFAULT, SORTING, FORCE_GIVEN_FIRST, FORCE_SURNAME_FIRST }

    class Builder internal constructor() {
        private var locale = ULocale.getDefault()
        private var length = Length.DEFAULT
        private var usage = Usage.REFERRING
        private var formality = Formality.DEFAULT
        private var order = DisplayOrder.DEFAULT
        private var allCaps = false

        fun setLocale(locale: ULocale?): Builder = apply { if (locale != null) this.locale = locale }
        fun setLength(length: Length): Builder = apply { this.length = length }
        fun setUsage(usage: Usage): Builder = apply { this.usage = usage }
        fun setFormality(formality: Formality): Builder = apply { this.formality = formality }
        fun setDisplayOrder(order: DisplayOrder): Builder = apply { this.order = order }
        fun setSurnameAllCaps(allCaps: Boolean): Builder = apply { this.allCaps = allCaps }

        fun build(): PersonNameFormatter = PersonNameFormatter(
            PersonNameFormatterImpl(locale, length, usage, formality, order, allCaps)
        )
    }

    fun toBuilder(): Builder = builder().setLocale(impl.locale).setLength(impl.length).setUsage(impl.usage)
        .setFormality(impl.formality).setDisplayOrder(impl.displayOrder).setSurnameAllCaps(impl.surnameAllCaps)

    fun formatToString(name: PersonName): String = impl.formatToString(name)

    @Deprecated("Use builder() to select CLDR patterns")
    constructor(
        locale: ULocale,
        gnFirstPatterns: Array<String>,
        snFirstPatterns: Array<String>?,
        gnFirstLocales: Array<String>?,
        snFirstLocales: Array<String>?,
    ) : this(PersonNameFormatterImpl(locale, gnFirstPatterns, snFirstPatterns, gnFirstLocales, snFirstLocales))

    override fun toString(): String = impl.toString()

    companion object {
        @JvmStatic fun builder(): Builder = Builder()
    }
}
