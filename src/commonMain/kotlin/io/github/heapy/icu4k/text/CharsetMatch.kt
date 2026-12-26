// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2005-2012, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import io.github.heapy.icu4k.charset.CharsetICU
import io.github.heapy.icu4k.charset.UnsupportedCharsetException
import io.github.heapy.icu4k.util.BinaryBuffer
import io.github.heapy.icu4k.util.ICUUncheckedIOException

/** Detection metadata tied to the original input, independent of subsequent detector configuration. */
class CharsetMatch internal constructor(
    private val candidate: CharsetCandidate,
    private val bytes: ByteArray?,
    private val stream: CharsetInput?,
) : Comparable<CharsetMatch> {
    fun getName(): String = candidate.name
    fun getLanguage(): String? = candidate.language
    fun getConfidence(): Int = candidate.confidence

    override fun compareTo(other: CharsetMatch): Int = getConfidence().compareTo(other.getConfidence())

    private fun charset(): CharsetICU =
        CharsetICU.forNameICU(getName().removeSuffix("_rtl").removeSuffix("_ltr"))

    /** Array matches create independent readers. Stream matches share the original marked input. */
    fun getReader(): CharsetReader? = try {
        val source = stream ?: CharsetInput.from(BinaryBuffer(checkNotNull(bytes)))
        source.reset()
        CharsetReader(source, charset())
    } catch (_: ICUUncheckedIOException) {
        null
    } catch (_: UnsupportedCharsetException) {
        null
    }

    fun getString(): String = getString(-1)

    /** As in ICU4J, [maxLength] applies only to streams. Count UTF-16 units and ignore nonpositive limits. */
    fun getString(maxLength: Int): String {
        if (bytes != null) return charset().decode(bytes)
        val reader = getReader() ?: throw ICUUncheckedIOException("Cannot open reader for ${getName()}")
        return reader.use { it.readText(maxLength) }
    }
}
