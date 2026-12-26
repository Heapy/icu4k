// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 2007-2012, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl.duration.impl

import io.github.heapy.icu4k.util.ULocale

object Utils {
    fun localeFromString(s: String): ULocale {
        val fields = s.split('_', limit = 3)
        return ULocale(fields.first(), fields.getOrNull(1).orEmpty(), fields.getOrNull(2).orEmpty())
    }

    class ChineseDigits private constructor(
        internal val digits: String,
        internal val units: String,
        internal val levels: String,
        internal val liang: Char,
        internal val ko: Boolean = false,
    ) {
        companion object {
            val DEBUG = ChineseDigits("0123456789s", "sbq", "WYZ", 'L')
            val TRADITIONAL = ChineseDigits("零一二三四五六七八九十", "十百千", "萬億兆", '兩')
            val SIMPLIFIED = ChineseDigits("零一二三四五六七八九十", "十百千", "万亿兆", '两')
            val KOREAN = ChineseDigits("영일이삼사오육칠팔구십", "십백천", "만억?", '이', true)
        }
    }

    fun chineseNumber(n: Long, zh: ChineseDigits): String {
        val magnitude = kotlin.math.abs(n)
        if (magnitude <= 10) return (if (magnitude == 2L) zh.liang else zh.digits[magnitude.toInt()]).toString()
        val buf = CharArray(40)
        val digits = magnitude.toString()
        var inZero = true
        var forcedZero = false
        var x = buf.size
        var unit = -1
        var level = -1
        // Build four-place groups, retaining placeholders until empty levels have been resolved.
        for (i in digits.lastIndex downTo 0) {
            if (unit == -1) {
                if (level != -1) {
                    buf[--x] = zh.levels[level]
                    inZero = true
                    forcedZero = false
                }
                unit++
            } else {
                buf[--x] = zh.units[unit++]
                if (unit == 3) {
                    unit = -1
                    level++
                }
            }
            val digit = digits[i] - '0'
            if (digit == 0) {
                if (x < buf.lastIndex && unit != 0) buf[x] = '*'
                if (inZero || forcedZero) buf[--x] = '*'
                else {
                    buf[--x] = zh.digits[0]
                    inZero = true
                    forcedZero = unit == 1
                }
            } else {
                inZero = false
                buf[--x] = zh.digits[digit]
            }
        }
        if (magnitude > 1_000_000L) {
            var last = true
            var i = buf.size - 3
            do {
                if (buf[i] == '0') break
                i -= 8
                last = !last
            } while (i > x)
            i = buf.size - 7
            do {
                if (buf[i] == zh.digits[0] && !last) buf[i] = '*'
                i -= 8
                last = !last
            } while (i > x)
            if (magnitude >= 100_000_000L) {
                i = buf.size - 8
                do {
                    if ((maxOf(x, i - 7) until i).all { buf[it] == '*' }) {
                        buf[i] = if (buf[i + 1] != '*' && buf[i + 1] != zh.digits[0]) zh.digits[0] else '*'
                    }
                    i -= 8
                } while (i > x)
            }
        }
        for (i in x until buf.size) {
            if (buf[i] != zh.digits[2]) continue
            if (i < buf.lastIndex && buf[i + 1] == zh.units[0]) continue
            if (i > x && (buf[i - 1] == zh.units[0] || buf[i - 1] == zh.digits[0] || buf[i - 1] == '*')) continue
            buf[i] = zh.liang
        }
        if (buf[x] == zh.digits[1] && (zh.ko || buf[x + 1] == zh.units[0])) x++
        return buildString { for (i in x until buf.size) if (buf[i] != '*') append(buf[i]) }
    }
}
