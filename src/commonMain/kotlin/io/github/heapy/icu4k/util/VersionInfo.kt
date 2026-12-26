// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import io.github.heapy.icu4k.impl.createCacheMap

/** Canonical instances of four unsigned byte-sized version components, ordered lexicographically. */
class VersionInfo private constructor(private val packed: UInt) : Comparable<VersionInfo> {
    val major: Int get() = (packed shr 24).toInt()
    val minor: Int get() = ((packed shr 16) and 255u).toInt()
    val milli: Int get() = ((packed shr 8) and 255u).toInt()
    val micro: Int get() = (packed and 255u).toInt()

    override fun compareTo(other: VersionInfo): Int {
        val high = (packed shr 1).toInt() - (other.packed shr 1).toInt()
        return if (high != 0) high else (packed.toInt() and 1) - (other.packed.toInt() and 1)
    }
    override fun equals(other: Any?): Boolean = other is VersionInfo && packed == other.packed
    override fun hashCode(): Int = packed.toInt()
    override fun toString(): String = "$major.$minor.$milli.$micro"

    fun getVersionString(minDigits: Int, maxDigits: Int): String {
        require(minDigits in 1..4 && maxDigits in minDigits..4) { "Invalid min/maxDigits range" }
        val components = listOf(major, minor, milli, micro)
        var count = maxDigits
        while (count > minDigits && components[count - 1] == 0) count--
        return components.take(count).joinToString(".")
    }

    companion object {
        private val instances = createCacheMap<Int>()
        private val timeZoneDataVersion: String by lazy {
            UResourceBundle.getBundleInstance(io.github.heapy.icu4k.impl.ICUData.ICU_BASE_NAME, "zoneinfo64").getString("TZVersion")
        }
        internal fun getTZDataVersion(): String = timeZoneDataVersion
        val ICU_VERSION: VersionInfo = getInstance(78, 3)
        val UCOL_BUILDER_VERSION: VersionInfo = getInstance(9)
        val UCOL_RUNTIME_VERSION: VersionInfo = getInstance(9)
        val UCOL_TAILORINGS_VERSION: VersionInfo = getInstance(1)
        const val ICU_DATA_VERSION_PATH = "78b"
        val ICU_DATA_VERSION: VersionInfo = ICU_VERSION
        val UNICODE_1_0: VersionInfo = getInstance(1)
        val UNICODE_1_0_1: VersionInfo = getInstance(1, 0, 1)
        val UNICODE_1_1_0: VersionInfo = getInstance(1, 1)
        val UNICODE_1_1_5: VersionInfo = getInstance(1, 1, 5)
        val UNICODE_2_0: VersionInfo = getInstance(2)
        val UNICODE_2_1_2: VersionInfo = getInstance(2, 1, 2)
        val UNICODE_2_1_5: VersionInfo = getInstance(2, 1, 5)
        val UNICODE_2_1_8: VersionInfo = getInstance(2, 1, 8)
        val UNICODE_2_1_9: VersionInfo = getInstance(2, 1, 9)
        val UNICODE_3_0: VersionInfo = getInstance(3)
        val UNICODE_3_0_1: VersionInfo = getInstance(3, 0, 1)
        val UNICODE_3_1_0: VersionInfo = getInstance(3, 1)
        val UNICODE_3_1_1: VersionInfo = getInstance(3, 1, 1)
        val UNICODE_3_2: VersionInfo = getInstance(3, 2)
        val UNICODE_4_0: VersionInfo = getInstance(4)
        val UNICODE_4_0_1: VersionInfo = getInstance(4, 0, 1)
        val UNICODE_4_1: VersionInfo = getInstance(4, 1)
        val UNICODE_5_0: VersionInfo = getInstance(5)
        val UNICODE_5_1: VersionInfo = getInstance(5, 1)
        val UNICODE_5_2: VersionInfo = getInstance(5, 2)
        val UNICODE_6_0: VersionInfo = getInstance(6)
        val UNICODE_6_1: VersionInfo = getInstance(6, 1)
        val UNICODE_6_2: VersionInfo = getInstance(6, 2)
        val UNICODE_6_3: VersionInfo = getInstance(6, 3)
        val UNICODE_7_0: VersionInfo = getInstance(7)
        val UNICODE_8_0: VersionInfo = getInstance(8)
        val UNICODE_9_0: VersionInfo = getInstance(9)
        val UNICODE_10_0: VersionInfo = getInstance(10)
        val UNICODE_11_0: VersionInfo = getInstance(11)
        val UNICODE_12_0: VersionInfo = getInstance(12)
        val UNICODE_12_1: VersionInfo = getInstance(12, 1)
        val UNICODE_13_0: VersionInfo = getInstance(13)
        val UNICODE_14_0: VersionInfo = getInstance(14)
        val UNICODE_15_0: VersionInfo = getInstance(15)
        val UNICODE_15_1: VersionInfo = getInstance(15, 1)
        val UNICODE_16_0: VersionInfo = getInstance(16)
        val UNICODE_17_0: VersionInfo = getInstance(17)

        fun main(@Suppress("UNUSED_PARAMETER") args: Array<String>?) {
            versionReport().forEach { println(it) }
        }

        internal fun versionReport(): List<String> = listOf(
            "International Components for Unicode for Kotlin ${ICU_VERSION.getVersionString(2, 2)}",
            "",
            "Implementation Version: ${ICU_VERSION.getVersionString(2, 4)}",
            "Unicode Data Version:   ${UNICODE_17_0.getVersionString(2, 4)}",
            "CLDR Data Version:      ${LocaleData.getCLDRVersion().getVersionString(2, 4)}",
            "Time Zone Data Version: ${getTZDataVersion()}",
        )

        fun getInstance(major: Int, minor: Int = 0, milli: Int = 0, micro: Int = 0): VersionInfo {
            require(major in 0..255 && minor in 0..255 && milli in 0..255 && micro in 0..255) {
                "Version components must be in 0..255"
            }
            val key = (major shl 24) or (minor shl 16) or (milli shl 8) or micro
            instances.get(key)?.let { return it as VersionInfo }
            val version = VersionInfo(key.toUInt())
            return instances.putIfAbsent(key, version) as VersionInfo? ?: version
        }

        /** Preserves ICU's acceptance of empty components (including an empty string). */
        fun getInstance(version: String): VersionInfo {
            val components = IntArray(4)
            var component = 0
            for (char in version) {
                require(component < 4) { "Version has more than four components" }
                if (char == '.') {
                    component++
                } else {
                    require(char in '0'..'9') { "Invalid version digit" }
                    // Check before multiplication so oversized input cannot wrap around.
                    val next = components[component] * 10 + (char - '0')
                    require(next <= 255) { "Version components must be in 0..255" }
                    components[component] = next
                }
            }
            return getInstance(components[0], components[1], components[2], components[3])
        }
    }
}
