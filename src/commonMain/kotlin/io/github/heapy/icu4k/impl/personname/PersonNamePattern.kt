// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.personname

import io.github.heapy.icu4k.lang.UCharacter
import io.github.heapy.icu4k.text.PersonName
import io.github.heapy.icu4k.text.PersonName.FieldModifier
import io.github.heapy.icu4k.text.PersonName.NameField

/** Parsed CLDR name pattern with punctuation retained on either side of omitted fields. */
internal class PersonNamePattern(private val pattern: String, private val owner: PersonNameFormatterImpl) {
    private sealed interface Element
    private class Literal(val text: String) : Element
    private class Field(val id: NameField, val modifiers: Set<FieldModifier>) : Element

    private val elements = buildList<Element> {
        val token = StringBuilder()
        var inField = false
        var escape = false
        for (c in pattern) {
            if (escape) {
                token.append(c)
                escape = false
            } else when (c) {
                '\\' -> escape = true
                '{' -> {
                    require(!inField) { "Nested braces are not allowed in name patterns" }
                    if (token.isNotEmpty()) add(Literal(token.toString()))
                    token.clear()
                    inField = true
                }
                '}' -> {
                    require(inField) { "Unmatched closing brace in literal text" }
                    require(token.isNotEmpty()) { "No field name inside braces" }
                    val parts = token.split('-').filter { it.isNotEmpty() }
                    val id = NameField.forString(parts.first())
                    val mods = parts.drop(1).mapTo(linkedSetOf()) { FieldModifier.forString(it) }
                    if (id == NameField.SURNAME && owner.surnameAllCaps) mods.add(FieldModifier.ALL_CAPS)
                    add(Field(id, mods))
                    token.clear()
                    inField = false
                }
                else -> token.append(c)
            }
        }
        if (token.isNotEmpty()) add(Literal(token.toString()))
    }
    private val fields = elements.filterIsInstance<Field>()
    private val hasFullGiven = fields.any { it.id == NameField.GIVEN && FieldModifier.INITIAL !in it.modifiers }

    private fun Field.value(name: PersonName, moveGiven: Boolean = false): String? {
        val key = when {
            !moveGiven -> id
            id == NameField.SURNAME -> NameField.GIVEN
            id == NameField.GIVEN -> return null
            else -> id
        }
        val pending = modifiers.toMutableSet()
        var value = name.getFieldValue(key, pending) ?: return null
        for (modifier in pending) {
            value = owner.modifier.apply(modifier, value, FieldModifier.RETAIN in modifiers) ?: return null
        }
        return value
    }

    val fieldCount: Int get() = fields.size
    fun populated(name: PersonName): Int = fields.count { !it.value(name).isNullOrEmpty() }

    fun format(name: PersonName): String {
        val moveGiven = name.getFieldValue(NameField.SURNAME, mutableSetOf()) == null && !hasFullGiven
        val result = StringBuilder()
        val before = StringBuilder()
        val after = StringBuilder()
        var seenField = false
        var skipLeading = false
        var empty = false
        for (element in elements) {
            when (element) {
                is Literal -> if (!skipLeading) {
                    if (empty) after.append(element.text) else before.append(element.text)
                }
                is Field -> {
                    val text = element.value(name, moveGiven)
                    if (text.isNullOrEmpty()) {
                        if (seenField) {
                            empty = true
                            after.clear()
                        } else {
                            skipLeading = true
                            before.clear()
                        }
                    } else {
                        seenField = true
                        skipLeading = false
                        if (empty) {
                            result.append(coalesce(before, after))
                            after.clear()
                            empty = false
                        } else result.append(before)
                        before.clear()
                        result.append(text)
                    }
                }
            }
        }
        if (!empty) result.append(before)
        return result.toString()
    }

    private fun coalesce(left: StringBuilder, right: StringBuilder): String {
        if (left.endsWith(right)) right.clear()
        var a = 0
        while (a < left.length && !UCharacter.isWhitespace(left[a].code)) ++a
        var b = right.lastIndex
        while (b >= 0 && !UCharacter.isWhitespace(right[b].code)) --b
        if (a < left.length) ++a else if (b >= 0) --b
        return left.substring(0, a) + right.substring(b + 1)
    }

    override fun toString(): String = pattern
}
