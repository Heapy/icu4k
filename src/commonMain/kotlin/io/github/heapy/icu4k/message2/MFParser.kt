// © 2022 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.message2.MFDataModel.*
import io.github.heapy.icu4k.message2.StringUtils.isBidi
import io.github.heapy.icu4k.message2.StringUtils.isNameChar
import io.github.heapy.icu4k.message2.StringUtils.isNameStart
import io.github.heapy.icu4k.message2.StringUtils.isWhitespace
import io.github.heapy.icu4k.message2.StringUtils.toNfc
import io.github.heapy.icu4k.text.UTF16
import kotlin.jvm.JvmStatic

/** MessageFormat 2 parser. Positions and diagnostics use UTF-16 offsets. */
class MFParser private constructor(private val input: String) {
    private var pos = 0

    private fun parseMessage(): Message {
        skip()
        val message = when {
            peek() == '.' -> complexMessage()
            input.startsWith("{{", pos) -> PatternMessage(emptyList(), quotedPattern()).also { skip() }
            else -> {
                pos = 0
                PatternMessage(emptyList(), pattern())
            }
        }
        if (pos != input.length) fail("Content detected after the end of the message.")
        MFDataModelValidator(message).validate()
        return message
    }

    private fun pattern(): Pattern {
        val pattern = Pattern()
        while (pos < input.length && peek() != '}') {
            pattern.parts += if (peek() == '{') placeholder()!! else StringPart(text())
        }
        return pattern
    }

    private fun text(): String = buildString {
        while (pos < input.length) {
            val cp = read()
            if (cp == '\\'.code) {
                val escaped = read()
                if (!isEscape(escaped)) append('\\')
                UTF16.append(this, escaped)
            } else if (StringUtils.isTextChar(cp)) {
                UTF16.append(this, cp)
            } else {
                pos -= UTF16.getCharCount(cp)
                if (cp == 0) fail("Invalid text character")
                break
            }
        }
    }

    private fun placeholder(): Expression? {
        if (peek() != '{') return null
        pos++
        skip()
        val result = when (peek()) {
            '#', '/' -> markup()
            '$' -> VariableExpression(variable(), function(true), attributes())
            ':' -> FunctionExpression(function(false)!!, attributes())
            else -> {
                val arg = literal(true) ?: fail("Literal expression expected.")
                val function = if (isWhitespace(peekCode())) function(true) else null
                val hasSpace = isWhitespace(peekCode())
                val attributes = attributes()
                if (!hasSpace && attributes.isNotEmpty()) fail("syntax-error: missing space before attributes")
                LiteralExpression(arg, function, attributes)
            }
        }
        skip()
        expect('}', "Unclosed placeholder")
        return result
    }

    private fun function(required: Boolean): FunctionRef? {
        val position = pos
        if (peek() == '}') return null
        val spaces = if (required) requireSpaces() else skip()
        when (peek()) {
            '}' -> pos -= spaces
            ':' -> {
                pos++
                return functionBody()
            }
            else -> pos = position
        }
        return null
    }

    private fun functionBody(): FunctionRef {
        val id = identifier() ?: fail("Function name missing")
        val options = linkedMapOf<String, Option>()
        var count = 0
        while (true) {
            val saved = pos
            skip()
            val name = identifier()
            if (name == null) {
                pos = saved - count
                break
            }
            skip()
            expect('=', "Expected '='")
            skip()
            val value = if (peek() == '$') variable() else literal(false)
                ?: fail("Options must have a value. An empty string should be quoted.")
            if (options.isNotEmpty() && count == 0) fail("Expected whitespace before option $name")
            if (name in options) fail("Duplicated option '$name'")
            options[name] = Option(name, value)
            count = skip()
        }
        return FunctionRef(id, options)
    }

    private fun markup(): Markup {
        var kind = if (input[pos++] == '/') Markup.Kind.CLOSE else Markup.Kind.OPEN
        val fn = functionBody()
        val attrs = attributes()
        skip()
        if (peek() == '/') {
            kind = Markup.Kind.STANDALONE
            pos++
        }
        return Markup(kind, fn.name, fn.options, attrs)
    }

    private fun attributes(): List<Attribute> = buildList {
        while (true) {
            val saved = pos
            skip()
            if (peek() != '@') {
                pos = saved
                break
            }
            pos++
            val id = identifier()
            val count = skip()
            val value = if (peek() == '=') {
                pos++
                skip()
                literal(false) ?: fail("Attributes must have a value after `=`")
            } else {
                pos -= count
                null
            }
            add(Attribute(id, value))
        }
    }

    private fun identifier(): String? {
        val namespace = name() ?: return null
        if (peek() != ':') return namespace
        pos++
        val local = name() ?: fail("Expected name after namespace '$namespace'")
        return "$namespace:$local"
    }

    private fun variable(): VariableRef {
        expect('$', "We can't get here")
        return VariableRef(name() ?: fail("Invalid variable reference following $"))
    }

    private fun literal(normalize: Boolean): Literal? {
        val value = if (peek() == '|') quotedLiteral() else {
            if (pos == input.length) fail("Expected unquoted-literal.")
            val start = pos
            while (pos < input.length) {
                val cp = codePoint()
                if (!isNameChar(cp)) break
                pos += UTF16.getCharCount(cp)
            }
            if (start == pos) return null
            input.substring(start, pos)
        }
        return Literal(if (normalize) toNfc(value) else value)
    }

    private fun quotedLiteral(): String = buildString {
        pos++
        while (true) {
            val cp = read()
            when {
                cp == '|'.code -> break
                cp == '\\'.code -> {
                    val escaped = read()
                    if (!isEscape(escaped)) fail("Invalid escape sequence inside quoted literal")
                    UTF16.append(this, escaped)
                }
                StringUtils.isQuotedChar(cp) -> UTF16.append(this, cp)
                else -> fail("expected ending '|'")
            }
        }
    }

    private fun complexMessage(): Message {
        val declarations = mutableListOf<Declaration>()
        while (true) {
            skip()
            if (peek() != '.') break
            pos++
            when (name() ?: fail("Expected a declaration after the '.'")) {
                "input" -> {
                    skip()
                    val expr = placeholder() as? VariableExpression
                        ?: fail("Variable expression required in .input declaration")
                    declarations.add(InputDeclaration(expr.arg.name, expr))
                }
                "local" -> {
                    requireSpaces()
                    val variable = variable()
                    skip()
                    expect('=', "local")
                    skip()
                    declarations.add(LocalDeclaration(variable.name, placeholder()))
                }
                "match" -> return selection(declarations)
                else -> break
            }
        }
        skip()
        if (pos == input.length) fail("Expected a quoted pattern or .match; got end-of-input")
        val pattern = quotedPattern()
        skip()
        return PatternMessage(declarations, pattern)
    }

    private fun selection(declarations: List<Declaration>): SelectMessage {
        val selectors = mutableListOf<Expression>()
        while (true) {
            requireSpaces()
            if (peek() != '$') break
            selectors.add(VariableExpression(variable(), null))
        }
        if (selectors.isEmpty()) fail("There should be at least one selector expression.")
        val variants = mutableListOf<Variant>()
        while (true) {
            val keys = mutableListOf<LiteralOrCatchallKey>()
            while (peek() != '{') {
                val count = if (keys.isEmpty()) skip() else requireSpaces()
                when (peek()) {
                    '*' -> {
                        pos++
                        keys.add(CatchallKey())
                    }
                    null -> {
                        pos -= count
                        break
                    }
                    else -> keys.add(literal(true) ?: break)
                }
            }
            skip()
            if (pos == input.length) {
                if (keys.isNotEmpty()) fail("After selector keys it is mandatory to have a pattern.")
                break
            }
            variants.add(Variant(keys, quotedPattern()))
        }
        return SelectMessage(declarations, selectors, variants)
    }

    private fun quotedPattern(): Pattern {
        expect('{', "Expected { for a complex body")
        expect('{', "Expected second { for a complex body")
        val result = pattern()
        expect('}', "Expected } to end a complex body")
        expect('}', "Expected second } to end a complex body")
        return result
    }

    private fun name(): String? {
        val saved = pos
        if (isBidi(peekCode())) pos++
        if (pos == input.length) fail("Expected name or namespace.")
        val start = pos
        if (!isNameStart(read())) {
            pos = saved
            return null
        }
        while (pos < input.length) {
            val cp = codePoint()
            if (!isNameChar(cp)) break
            pos += UTF16.getCharCount(cp)
        }
        val end = pos
        if (isBidi(peekCode())) pos++
        return toNfc(input.substring(start, end))
    }

    private fun requireSpaces(): Int {
        while (isBidi(peekCode())) pos++
        val start = pos
        while (isWhitespace(peekCode())) pos++
        val count = pos - start
        if (count == 0) fail("Space expected")
        skip()
        return count
    }

    private fun skip(): Int {
        val start = pos
        while (isWhitespace(peekCode()) || isBidi(peekCode())) pos++
        return pos - start
    }

    private fun peek(): Char? = input.getOrNull(pos)
    private fun peekCode(): Int = peek()?.code ?: -1
    private fun codePoint(): Int = UTF16.charAt(input, pos)
    private fun read(): Int {
        if (pos >= input.length) return -1
        val cp = codePoint()
        pos += UTF16.getCharCount(cp)
        return cp
    }
    private fun isEscape(cp: Int): Boolean = cp == '\\'.code || cp == '|'.code || cp == '{'.code || cp == '}'.code

    private fun expect(char: Char, message: String) {
        if (read() != char.code) fail(message)
    }

    private fun fail(message: String): Nothing {
        val context = input.substring(0, pos) + "^^^" + input.substring(pos)
        throw MFParseException("Parse error [$pos]: $message\n$context", pos)
    }

    companion object {
        @JvmStatic
        fun parse(input: String?): Message = MFParser(requireNotNull(input) { "Input string should not be null" }).parseMessage()
    }
}
