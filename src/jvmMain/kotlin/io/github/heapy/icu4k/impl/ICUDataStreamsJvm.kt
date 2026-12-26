// © 2016 and later: Unicode, Inc. and others.
// Copyright (C) 1996-2016, International Business Machines Corporation and others. All Rights Reserved.
// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.impl

import io.github.heapy.icu4k.util.MissingResourceException
import java.io.InputStream
import java.nio.ByteBuffer

fun ICUData.getStream(resourceName: String): InputStream? =
    getBytes(resourceName.removePrefix("data/icudata/"))?.inputStream()

fun ICUData.getRequiredStream(resourceName: String): InputStream = getStream(resourceName)
    ?: throw MissingResourceException("could not locate data $resourceName", "com.ibm.icu.impl", resourceName)

fun ICUData.getStream(loader: ClassLoader, resourceName: String): InputStream? = loader.getResourceAsStream(resourceName)

fun ICUData.getRequiredStream(loader: ClassLoader, resourceName: String): InputStream = getStream(loader, resourceName)
    ?: throw MissingResourceException("could not locate data", loader.toString(), resourceName)

fun ICUData.getStream(root: Class<*>, resourceName: String): InputStream? = root.getResourceAsStream(resourceName)

fun ICUData.getRequiredStream(root: Class<*>, resourceName: String): InputStream = getStream(root, resourceName)
    ?: throw MissingResourceException("could not locate data $resourceName", root.packageName, resourceName)

/** The buffer capacity follows ICU's growth policy. Only bytes below its limit are input. */
fun ICUBinary.getByteBufferFromInputStreamAndCloseStream(input: InputStream): ByteBuffer = input.use {
    val estimate = it.available()
    var bytes = ByteArray(if (estimate > 32) estimate else 128)
    var length = 0
    while (true) {
        if (length < bytes.size) {
            val read = it.read(bytes, length, bytes.size - length)
            if (read < 0) break
            if (read > 0) {
                length += read
                continue
            }
        }
        val byte = it.read()
        if (byte < 0) break
        if (length == bytes.size) {
            val capacity = 2 * bytes.size
            bytes = bytes.copyOf(when {
                capacity < 128 -> 128
                capacity < 16384 -> capacity * 2
                else -> capacity
            })
        }
        bytes[length++] = byte.toByte()
    }
    ByteBuffer.wrap(bytes, 0, length)
}
