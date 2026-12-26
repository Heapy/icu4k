// SPDX-License-Identifier: Unicode-3.0
@file:Suppress("DEPRECATION")

package io.github.heapy.icu4k.message2

import com.ibm.icu.message2.MFParseException as JError
import com.ibm.icu.message2.MFParser as JParser
import com.ibm.icu.message2.MFSerializer as JSerializer
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class MFParserOracleTest {
    private val samples = listOf(
        "", "  ", "Hello { \$name }!", "{{.literal}}", "  {{hello}} ", "\\{\\}\\\\\\|\\x",
        "🙂{\$e\u0301 :number minimumFractionDigits=2 @flags @a=|one two|}",
        "{|a b\\|c| :a:b key=\$value @source} {#style class=|x y|}text{/style}{#empty /}",
        "{:foo foo=bar @hello}", "{1.2e-6} {||} {|\u0301e|}", "{\u2067\$🙂\u2069 :string}",
        ".local \$v = {42 :number} .input {\$s :string} {{ {\$s} = {\$v} }}",
        ".match \$x yes {{Y}} * {{N}}", ".input {\$n :number} .match \$n 0 {{none}} one {{1}} * {{{\$n}}}",
        ".match \$x \$y |> <| a {{#}} * * {{.}}", ".input {\$x}\n.match \$x\none {{first}}\n* {{last}}",
        "}", "{", "{\$}", "{\$n:fn}", "{:}", "{a@x}", "{|a\\z|}", "{#b", "{{x}", "{12:bad}",
        ".match x", ".local x", ".match \$v a {{1}} a {{2}} * {{3}}", ".input {\$x} .input {\$x} {{}}",
        ".match \$a \$b * {{x}}", ".match \$a a {{x}}", "{\$x :abc k=v k=other}", "{{}} tail",
    )

    private fun compare(input: String) {
        val expected = runCatching { JSerializer.dataModelToString(JParser.parse(input)) }
        val actual = runCatching { MFSerializer.dataModelToString(MFParser.parse(input)) }
        val error = expected.exceptionOrNull()
        val local = actual.exceptionOrNull()
        if (error is JError) {
            assertEquals(error.errorOffset, (local as? MFParseException)?.getErrorOffset(), "$input $local")
            assertEquals(error.message, local?.message, input)
        } else {
            assertEquals(error?.javaClass, local?.javaClass, "$input $local")
            assertEquals(expected.getOrNull(), actual.getOrNull(), input)
        }
    }

    @Test fun syntaxAndSerialization() = samples.forEach(::compare)

    @Test
    fun deterministicInsertionsAndDeletions() {
        val random = Random(783)
        val insertions = listOf(" ", ":", ".", "{", "}", "$", "\\", "|", "@", "=", "a", "1", "🙂", "\u200e", "\u3000")
        for (sample in samples) repeat(50) {
            val p = random.nextInt(sample.length + 1)
            if (p < sample.length && sample[p].isLowSurrogate()) return@repeat
            val end = if (p < sample.length && random.nextBoolean()) {
                p + if (sample[p].isHighSurrogate()) 2 else 1
            } else p
            val replacement = if (end != p && random.nextBoolean()) "" else insertions.random(random)
            compare(sample.replaceRange(p, end, replacement))
        }
    }
}
