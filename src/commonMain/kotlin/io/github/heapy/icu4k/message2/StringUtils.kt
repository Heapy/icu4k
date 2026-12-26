// © 2024 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.text.Normalizer2

/** Code point classes from the MessageFormat 2 grammar. */
internal object StringUtils {
    fun isSimpleStartChar(cp: Int): Boolean = cp in 1..8 || cp in 11..12 || cp in 14..31 ||
        cp in 0x21..0x2d || cp in 0x2f..0x5b || cp in 0x5d..0x7a || cp == 0x7c ||
        cp in 0x7e..0x2fff || cp in 0x3001..0x10ffff

    fun isTextChar(cp: Int): Boolean =
        cp in 1..0x5b || cp in 0x5d..0x7a || cp == 0x7c || cp in 0x7e..0x10ffff

    fun isQuotedChar(cp: Int): Boolean = cp in 1..0x5b || cp in 0x5d..0x7b || cp in 0x7d..0x10ffff
    fun isWhitespace(cp: Int): Boolean = cp == 0x20 || cp == 9 || cp == 13 || cp == 10 || cp == 0x3000
    fun isBidi(cp: Int): Boolean = cp == 0x061c || cp == 0x200e || cp == 0x200f || cp in 0x2066..0x2069
    fun isNameStart(cp: Int): Boolean = when (cp) {
        in 0x41..0x5a, in 0x61..0x7a, 0x2b, 0x5f, in 0xa1..0x61b, in 0x61d..0x167f,
        in 0x1681..0x1fff, in 0x200b..0x200d, in 0x2010..0x2027, in 0x2030..0x205e,
        in 0x2060..0x2065, in 0x206a..0x2fff, in 0x3001..0xd7ff, in 0xe000..0xfdcf,
        in 0xfdf0..0xfffd -> true
        in 0x10000..0x10fffd -> cp and 0xffff <= 0xfffd
        else -> false
    }

    fun isNameChar(cp: Int): Boolean = isNameStart(cp) || cp in 0x30..0x39 || cp == 0x2d || cp == 0x2e
    fun toNfc(value: CharSequence): String = Normalizer2.getNFCInstance().normalize(value)
}
