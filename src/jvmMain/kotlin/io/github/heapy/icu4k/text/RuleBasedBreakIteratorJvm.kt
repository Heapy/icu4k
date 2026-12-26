// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.impl.ICUBinary
import io.github.heapy.icu4k.impl.getByteBufferFromInputStreamAndCloseStream
import io.github.heapy.icu4k.impl.readBreakData
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer

fun RuleBasedBreakIterator.Companion.compileRules(rules: String, ruleBinary: OutputStream) {
    ruleBinary.write(compileRules(rules))
}

fun RuleBasedBreakIterator.Companion.getInstanceFromCompiledRules(input: InputStream): RuleBasedBreakIterator =
    getInstanceFromCompiledRules(ICUBinary.getByteBufferFromInputStreamAndCloseStream(input))

fun RuleBasedBreakIterator.Companion.getInstanceFromCompiledRules(bytes: ByteBuffer): RuleBasedBreakIterator =
    bytes.readBreakData { getInstanceFromCompiledRules(it) }
