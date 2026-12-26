// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.util

import java.io.IOException
import java.io.Reader

/** Read one component without buffering past its terminating newline. */
fun VTimeZone.Companion.create(reader: Reader): VTimeZone? = try {
    create(sequence {
        val line = StringBuilder()
        while (true) {
            when (val c = reader.read()) {
                -1 -> {
                    if (line.isNotEmpty()) yield(line.toString())
                    break
                }
                13 -> Unit
                10 -> {
                    yield(line.toString())
                    line.clear()
                }
                else -> line.append(c.toChar())
            }
        }
    })
} catch (_: IOException) {
    null
}
