// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.message2.MFDataModel.*
import io.github.heapy.icu4k.text.UTF16
import kotlin.jvm.JvmStatic

/** Serializes a MessageFormat 2 syntax tree using ICU's quoting and spacing rules. */
class MFSerializer {
    private var quoted = false
    private var needSpace = false
    private val out = StringBuilder()

    private fun message(message: Message): String {
        if (message.declarations.isNotEmpty()) quoted = true
        for (declaration in message.declarations) {
            space()
            when (declaration) {
                is InputDeclaration -> out.append(".input ")
                is LocalDeclaration -> out.append(".local $").append(declaration.name).append(" = ")
            }
            declaration.value?.let(::expression)
            needSpace = true
        }
        when (message) {
            is PatternMessage -> pattern(message.pattern)
            is SelectMessage -> {
                quoted = true
                space()
                out.append(".match")
                for (selector in message.selectors) {
                    out.append(' ')
                    if (selector is VariableExpression) argument(selector.arg) else expression(selector)
                }
                for (variant in message.variants) {
                    for (key in variant.keys) {
                        out.append(' ')
                        if (key is CatchallKey) out.append('*') else literal((key as Literal).value)
                    }
                    out.append(' ')
                    pattern(variant.value)
                }
            }
        }
        return out.toString()
    }

    private fun pattern(pattern: Pattern) {
        space()
        if (quoted) out.append("{{")
        for (part in pattern.parts) {
            when (part) {
                is StringPart -> {
                    if (!quoted && part.value.startsWith('.')) {
                        quoted = true
                        out.append("{{")
                    }
                    for (c in part.value) {
                        if (c == '\\' || c == '{' || c == '}') out.append('\\')
                        out.append(c)
                    }
                }
                is Expression -> expression(part)
            }
        }
        if (quoted) out.append("}}")
    }

    private fun expression(expression: Expression) {
        out.append('{')
        when (expression) {
            is LiteralExpression -> {
                argument(expression.arg)
                needSpace = true
                function(expression.function)
            }
            is VariableExpression -> {
                argument(expression.arg)
                needSpace = true
                function(expression.function)
            }
            is FunctionExpression -> function(expression.function)
            is Markup -> {
                out.append(if (expression.kind == Markup.Kind.CLOSE) '/' else '#').append(expression.name)
                options(expression.options)
            }
        }
        for (attribute in expression.attributes) {
            out.append(" @").append(attribute.name)
            if (attribute.value != null) {
                out.append('=')
                argument(attribute.value)
            }
        }
        if (expression is Markup && expression.kind == Markup.Kind.STANDALONE) out.append('/')
        out.append('}')
        if (expression is VariableExpression) needSpace = false
    }

    private fun function(function: FunctionRef?) {
        if (function == null) return
        space()
        out.append(':').append(function.name)
        options(function.options)
    }

    private fun options(options: Map<String, Option>) {
        for (option in options.values) {
            out.append(' ').append(option.name).append('=')
            argument(option.value)
        }
    }

    private fun argument(arg: LiteralOrVariableRef) {
        when (arg) {
            is Literal -> literal(arg.value)
            is VariableRef -> out.append('$').append(arg.name)
        }
    }

    private fun literal(value: String) {
        var index = 0
        while (index < value.length) {
            val cp = UTF16.charAt(value, index)
            if (!StringUtils.isNameChar(cp)) break
            index += UTF16.getCharCount(cp)
        }
        if (index == value.length && index > 0) {
            out.append(value)
            return
        }
        out.append('|')
        for (c in value) {
            if (c == '\\' || c == '|') out.append('\\')
            out.append(c)
        }
        out.append('|')
    }

    private fun space() {
        if (needSpace) out.append(' ')
        needSpace = false
    }

    companion object {
        @JvmStatic fun dataModelToString(message: Message): String = MFSerializer().message(message)
    }
}
