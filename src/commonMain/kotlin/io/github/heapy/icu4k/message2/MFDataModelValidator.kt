// © 2024 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.message2.MFDataModel.*

internal class MFDataModelValidator(private val message: Message) {
    private val declared = mutableSetOf<String>()

    fun validate() {
        for (declaration in message.declarations) {
            val value = declaration.value
            val function = when (value) {
                is LiteralExpression -> value.function
                is VariableExpression -> value.function
                is FunctionExpression -> value.function
                is Markup, null -> null
            }
            for (option in function?.options.orEmpty().values) {
                if (option.value is VariableRef) declare(option.value.name)
            }
            when (declaration) {
                is InputDeclaration -> declare(declaration.value.arg.name)
                is LocalDeclaration -> {
                    if (value is VariableExpression) declared.add(value.arg.name)
                    declare(declaration.name)
                }
            }
        }
        if (message is SelectMessage) {
            if (message.selectors.isEmpty()) fail("Selection messages must have selectors")
            if (message.variants.isEmpty()) fail("Selection messages must have at least one variant")
            val combinations = mutableSetOf<String>()
            var fallback = false
            for (variant in message.variants) {
                if (variant.keys.isEmpty()) fail("Selection variants must have at least one key")
                if (variant.keys.size != message.selectors.size) {
                    fail("Selection variants must have the same number of variants as the selectors.")
                }
                val combination = variant.keys.mapNotNull {
                    when (it) {
                        is CatchallKey -> CatchallKey.AS_KEY_STRING
                        is Literal -> it.value
                        is Variant -> null
                    }
                }.joinToString("<<::>>")
                if (!combinations.add(combination)) fail("Dumplicate combination of keys")
                if (variant.keys.all { it is CatchallKey }) fallback = true
            }
            if (!fallback) fail("There must be one variant with all the keys being '*'")
        }
    }

    private fun declare(name: String) {
        if (!declared.add(name)) fail("Variable '$name' already declared")
    }

    private fun fail(reason: String): Nothing = throw MFParseException(reason, -1)
}
