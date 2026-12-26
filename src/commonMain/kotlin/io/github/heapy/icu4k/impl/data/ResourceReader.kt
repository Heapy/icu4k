// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2001-2015, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.data

import io.github.heapy.icu4k.charset.CharsetICU
import io.github.heapy.icu4k.impl.ICUData
import io.github.heapy.icu4k.impl.PatternProps
import io.github.heapy.icu4k.text.CharsetInput
import io.github.heapy.icu4k.text.CharsetReader
import io.github.heapy.icu4k.util.BinaryBuffer
import io.github.heapy.icu4k.util.ICUUncheckedIOException

/** Line-oriented ICU resources. Reopenable sources can be reset even after close. */
class ResourceReader private constructor(
    private val resourceName: String,
    encoding: String?,
    private val open: () -> CharsetInput,
    private val reopenable: Boolean,
) : AutoCloseable {
    private val charset = CharsetICU.forNameICU(encoding ?: "UTF-8")
    private var reader: CharsetReader? = CharsetReader(open(), charset)
    private val buffer = CharArray(2048)
    private var position = 0
    private var limit = 0
    private var skipLF = false
    private var lineNo = 0

    constructor(resourceName: String, encoding: String? = null) : this("data/$resourceName", encoding, {
        val path = resourceName.removePrefix("icudata/")
        val bytes = ICUData.getBytes(path) ?: throw IllegalArgumentException("Can't open data/$resourceName")
        CharsetInput.from(BinaryBuffer(bytes))
    }, true)

    constructor(bytes: ByteArray, resourceName: String, encoding: String? = null) :
        this(resourceName, encoding, { CharsetInput.from(BinaryBuffer(bytes)) }, true)

    constructor(input: CharsetInput, resourceName: String, encoding: String? = null) :
        this(resourceName, encoding, { input }, false)

    constructor(resourceName: String, encoding: String? = null, open: () -> CharsetInput) :
        this(resourceName, encoding, open, true)

    fun readLine(): String? {
        val source = reader ?: throw ICUUncheckedIOException("Reader is closed")
        lineNo++
        val result = StringBuilder()
        while (true) {
            if (position == limit) {
                val n = source.read(buffer)
                if (n < 0) {
                    if (result.isEmpty()) return null
                    break
                }
                position = 0
                limit = n
            }
            if (skipLF) {
                skipLF = false
                if (buffer[position] == '\n') {
                    position++
                    continue
                }
            }
            val start = position
            while (position < limit && buffer[position] != '\r' && buffer[position] != '\n') position++
            result.appendRange(buffer, start, position)
            if (position < limit) {
                skipLF = buffer[position++] == '\r'
                break
            }
        }
        if (lineNo == 1 && (result.firstOrNull() == '\ufeff' || result.firstOrNull() == '\uffef')) {
            return result.substring(1)
        }
        return result.toString()
    }

    fun readLineSkippingComments(trim: Boolean = false): String? {
        while (true) {
            val line = readLine() ?: return null
            val start = PatternProps.skipWhiteSpace(line, 0)
            if (start < line.length && line[start] != '#') return if (trim) line.substring(start) else line
        }
    }

    fun getLineNumber(): Int = lineNo
    fun describePosition(): String = "$resourceName:$lineNo"

    fun reset() {
        if (lineNo == 0 && reader != null) return
        if (!reopenable) throw UnsupportedOperationException("The source cannot be reopened")
        close()
        reader = CharsetReader(open(), charset)
        position = 0
        limit = 0
        skipLF = false
        lineNo = 0
    }

    override fun close() {
        val source = reader ?: return
        reader = null
        source.close()
    }
}
