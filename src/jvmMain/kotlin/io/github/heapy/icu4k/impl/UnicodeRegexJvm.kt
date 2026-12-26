// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import java.io.FileInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.util.regex.Pattern

fun UnicodeRegex.Companion.compile(regex: String, options: Int): Regex =
    Pattern.compile(fix(regex), options).toRegex()

fun UnicodeRegex.Companion.appendLines(
    result: MutableList<String>, file: String, encoding: String? = null,
): MutableList<String> = FileInputStream(file).use { appendLines(result, it, encoding) }

fun UnicodeRegex.Companion.appendLines(
    result: MutableList<String>, inputStream: InputStream, encoding: String? = null,
): MutableList<String> {
    val reader = InputStreamReader(inputStream, encoding ?: "UTF-8").buffered()
    while (true) result.add(reader.readLine() ?: break)
    return result
}
