// SPDX-License-Identifier: Unicode-3.0
package io.github.heapy.icu4k.text

import javax.xml.datatype.DatatypeConstants
import javax.xml.datatype.Duration

internal actual fun hostXmlDuration(value: Any?): XmlDuration? {
    if (value !is Duration) return null
    return XmlDuration(
        years = value.getField(DatatypeConstants.YEARS)?.toInt(),
        months = value.getField(DatatypeConstants.MONTHS)?.toInt(),
        days = value.getField(DatatypeConstants.DAYS)?.toInt(),
        hours = value.getField(DatatypeConstants.HOURS)?.toInt(),
        minutes = value.getField(DatatypeConstants.MINUTES)?.toInt(),
        seconds = value.getField(DatatypeConstants.SECONDS)?.toDouble(),
        negative = value.sign < 0,
    )
}
