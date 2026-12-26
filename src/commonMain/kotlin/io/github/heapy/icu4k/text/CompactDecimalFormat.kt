// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, Google, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.number.DecimalFormatCore
import io.github.heapy.icu4k.impl.number.DecimalFormatProperties
import io.github.heapy.icu4k.util.CurrencyAmount
import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmStatic

/** Locale-sensitive compact notation. Parsing compact numbers is unsupported in ICU4J. */
class CompactDecimalFormat private constructor(core: DecimalFormatCore?) : DecimalFormat(core) {
    typealias CompactStyle = io.github.heapy.icu4k.text.CompactStyle

    internal override fun newPortableClone(): DecimalFormat = CompactDecimalFormat(null)

    override fun parse(text: String?, position: ParsePosition?): Number? = throw UnsupportedOperationException()

    override fun parseCurrency(text: CharSequence?, position: ParsePosition?): CurrencyAmount? =
        throw UnsupportedOperationException()

    companion object {
        private const val serialVersionUID: Long = 4716293295276629682L

        @JvmStatic
        fun getInstance(locale: ULocale, style: CompactStyle): CompactDecimalFormat =
            CompactDecimalFormat(DecimalFormatCore.empty().apply {
                symbols = DecimalFormatSymbols.getInstance(locale)
                properties = DecimalFormatProperties().setCompactStyle(style).setGroupingSize(-2).setMinimumGroupingDigits(2)
                exportedProperties = DecimalFormatProperties()
                refreshFormatter()
            })
    }
}
