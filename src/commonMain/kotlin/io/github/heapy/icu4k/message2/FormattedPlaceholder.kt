// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.text.ConstrainedFieldPosition
import io.github.heapy.icu4k.text.FormatAttributedCharacterIterator
import io.github.heapy.icu4k.text.FormattedValue
import io.github.heapy.icu4k.text.attributedCharacterIterator

/** Unannotated text. It has no field positions, even when it contains digits. */
open class PlainStringFormattedValue(private val value: String) : FormattedValue {
    override val length: Int get() = value.length
    override fun get(index: Int): Char = value[index]
    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence = value.subSequence(startIndex, endIndex)
    override fun <A : Appendable> appendTo(appendable: A): A = appendable.apply { append(value) }
    override fun nextPosition(position: ConstrainedFieldPosition): Boolean = false
    override fun toCharacterIterator(): FormatAttributedCharacterIterator = attributedCharacterIterator(value, emptyList())
    override fun toString(): String = value
}

class FormattedPlaceholder(
    private val inputValue: Any?,
    private val formattedValue: FormattedValue,
    private val directionality: Directionality = Directionality.LTR,
    private val isolate: Boolean = false,
) {
    fun getInput(): Any? = inputValue
    fun getFormattedValue(): FormattedValue = formattedValue
    fun getDirectionality(): Directionality = directionality
    fun getIsolate(): Boolean = isolate
    override fun toString(): String = formattedValue.toString()
}

class FormattedMessage internal constructor(value: String) : PlainStringFormattedValue(value)
