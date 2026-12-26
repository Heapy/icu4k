// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2006-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.charset

import io.github.heapy.icu4k.text.UnicodeSet

/** A converter backed by ICU data or a common algorithm. Resolve names with [forNameICU]. */
class CharsetICU internal constructor(
    val icuCanonicalName: String,
    private val canonicalName: String,
    private val names: Set<String>,
    private val codec: CharsetCodec,
) : Comparable<CharsetICU> {
    fun name(): String = canonicalName
    fun aliases(): Set<String> = names.toSet()
    fun displayName(): String = canonicalName
    fun isRegistered(): Boolean = !canonicalName.startsWith("x-", ignoreCase = true)
    fun isFixedWidth(): Boolean = codec.fixed
    operator fun contains(other: CharsetICU?): Boolean = this == other
    override fun compareTo(other: CharsetICU): Int = canonicalName.compareTo(other.canonicalName, ignoreCase = true)
    override fun equals(other: Any?): Boolean = other is CharsetICU && canonicalName == other.canonicalName
    override fun hashCode(): Int = canonicalName.hashCode()
    override fun toString(): String = canonicalName

    /** Replace the contents of [setFillIn] with the round-trip repertoire. */
    fun getUnicodeSet(setFillIn: UnicodeSet, which: Int = ROUNDTRIP_SET) {
        require(which == ROUNDTRIP_SET)
        codec.repertoire(setFillIn.clear())
    }

    fun newEncoder(): CharsetEncoderICU = CharsetEncoderICU(this, codec.encoder(), codec.minBytes)
    fun newDecoder(): CharsetDecoderICU = CharsetDecoderICU(this, codec.decoder(), codec.maxChars)

    /** Use the ICU replacement sequence for malformed or unrepresentable input. */
    fun encode(text: String): ByteArray = newEncoder()
        .onMalformedInput(CharsetCodingErrorAction.REPLACE)
        .onUnmappableCharacter(CharsetCodingErrorAction.REPLACE)
        .encode(text)

    fun decode(bytes: ByteArray): String = newDecoder()
        .onMalformedInput(CharsetCodingErrorAction.REPLACE)
        .onUnmappableCharacter(CharsetCodingErrorAction.REPLACE)
        .decode(bytes)

    companion object {
        const val ROUNDTRIP_SET = 0
        @Deprecated("Only the round-trip set is supported by getUnicodeSet")
        const val ROUNDTRIP_AND_FALLBACK_SET = 1

        /** Only ICU converters are available. There is no platform charset fallback. */
        fun forNameICU(charsetName: String): CharsetICU =
            CharsetProviderICU().charsetForName(charsetName) ?: throw UnsupportedCharsetException(charsetName)
    }
}

class UnsupportedCharsetException(val charsetName: String) : IllegalArgumentException(charsetName)

internal class CharsetCodec(
    val decoder: () -> CharsetDecoderRuntime,
    val encoder: () -> CharsetEncoderRuntime,
    val minBytes: Int = 1,
    val fixed: Boolean = false,
    val maxChars: Float = 1f,
    val repertoire: (UnicodeSet) -> Unit,
) {
    companion object {
        fun mbcs(data: MBCSConverterData) = CharsetCodec(
            { CharsetMBCSDecoder(data) }, { CharsetMBCSEncoder(data) }, data.minBytesPerChar,
            fixed = data.sharedData.staticData.maxBytesPerChar == data.sharedData.staticData.minBytesPerChar,
        ) { data.addUnicodeSet(it) }

        fun fromName(name: String): CharsetCodec = when (name) {
            "US-ASCII", "ISO-8859-1" -> {
                val latin1 = name == "ISO-8859-1"
                CharsetCodec({ CharsetSingleByteDecoder(latin1) }, { CharsetSingleByteEncoder(latin1) }, fixed = true) {
                    it.add(0, if (latin1) 255 else 127)
                }
            }
            "UTF-8", "CESU-8" -> {
                val cesu = name == "CESU-8"
                CharsetCodec({ CharsetUtf8Decoder(cesu) }, { CharsetUtf8Encoder(cesu) }) {
                    if (cesu) complete(it) else scalars(it)
                }
            }
            "UTF-16", "UTF-16BE", "UTF-16LE", "UTF-16BE,version=1", "UTF-16LE,version=1",
            "UTF16_OppositeEndian", "UTF16_PlatformEndian",
            "UTF-32", "UTF-32BE", "UTF-32LE", "UTF32_OppositeEndian", "UTF32_PlatformEndian" -> {
                val big = when {
                    "BE" in name -> true
                    "LE" in name || name.endsWith("_OppositeEndian") -> false
                    else -> null
                }
                val version = if (name.endsWith(",version=1")) 1 else 0
                val utf32 = "32" in name
                CharsetCodec(
                    { if (utf32) CharsetUtf32Decoder(big) else CharsetUtf16Decoder(big, version) },
                    { CharsetUnicodeEncoder(utf32, big, version) },
                    if (utf32) 4 else 2, fixed = utf32, repertoire = ::scalars,
                )
            }
            "UTF-7", "IMAP-mailbox-name" -> {
                val imap = name == "IMAP-mailbox-name"
                CharsetCodec({ CharsetUtf7Decoder(imap) }, { CharsetUtf7Encoder(imap) }, repertoire = ::complete)
            }
            "x11-compound-text" -> {
                val ct = CharsetCompoundText()
                CharsetCodec({ ct.Decoder() }, { ct.Encoder() }, repertoire = ct::addUnicodeSet)
            }
            "LMBCS-1", "LMBCS-2", "LMBCS-3", "LMBCS-4", "LMBCS-5", "LMBCS-6",
            "LMBCS-8", "LMBCS-11", "LMBCS-16", "LMBCS-17", "LMBCS-18", "LMBCS-19" -> {
                val lm = CharsetLmbcs(name.substringAfter('-').toInt())
                CharsetCodec({ lm.Decoder() }, { lm.Encoder() }, repertoire = ::complete)
            }
            "ISCII,version=0", "ISCII,version=1", "ISCII,version=2", "ISCII,version=3", "ISCII,version=4",
            "ISCII,version=5", "ISCII,version=6", "ISCII,version=7", "ISCII,version=8" -> {
                val iscii = CharsetIscii(name.last().digitToInt())
                CharsetCodec({ iscii.Decoder() }, { iscii.Encoder() }, repertoire = iscii::addUnicodeSet)
            }
            "ISO_2022,locale=ja,version=0", "ISO_2022,locale=ja,version=1", "ISO_2022,locale=ja,version=2",
            "ISO_2022,locale=ja,version=3", "ISO_2022,locale=ja,version=4", "ISO_2022,locale=ko,version=0",
            "ISO_2022,locale=ko,version=1", "ISO_2022,locale=zh,version=0", "ISO_2022,locale=zh,version=1",
            "ISO_2022,locale=zh,version=2" -> {
                val iso = CharsetIso2022(name.substringAfter("locale=").substringBefore(','), name.last().digitToInt())
                CharsetCodec({ iso.Decoder() }, { iso.Encoder() }, repertoire = { iso.addUnicodeSet(it) })
            }
            "SCSU" -> {
                val scsu = CharsetScsu()
                CharsetCodec({ scsu.Decoder() }, { scsu.Encoder() }, repertoire = ::complete)
            }
            "BOCU-1" -> CharsetCodec(::CharsetBocu1Decoder, ::CharsetBocu1Encoder, repertoire = ::complete)
            "HZ" -> {
                val hz = CharsetHZ()
                CharsetCodec({ hz.Decoder() }, { hz.Encoder() }) { hz.addUnicodeSet(it) }
            }
            else -> mbcs(MBCSConverterData.load(name))
        }

        private fun scalars(set: UnicodeSet) {
            set.add(0, 0xd7ff)
            set.add(0xe000, 0x10ffff)
        }

        private fun complete(set: UnicodeSet) {
            set.add(0, 0x10ffff)
        }
    }
}
