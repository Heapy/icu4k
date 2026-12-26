// © 2025 and later: Unicode, Inc. and others.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.message2

import io.github.heapy.icu4k.util.ULocale
import kotlin.jvm.JvmStatic

enum class Directionality {
    UNKNOWN, LTR, RTL, AUTO, INHERIT;

    companion object {
        @JvmStatic fun of(locale: ULocale?): Directionality = when {
            locale == null -> INHERIT
            locale.isRightToLeft() -> RTL
            else -> LTR
        }
    }
}
