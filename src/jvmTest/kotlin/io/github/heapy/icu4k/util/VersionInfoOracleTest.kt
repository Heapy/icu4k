package io.github.heapy.icu4k.util

import com.ibm.icu.util.VersionInfo as JavaVersionInfo
import kotlin.test.*

class VersionInfoOracleTest {
    @Test fun allVersionConstantsAndReport() {
        for (field in JavaVersionInfo::class.java.fields) {
            if (field.type != JavaVersionInfo::class.java && field.type != String::class.java) continue
            val companion = VersionInfo.Companion
            val actual = if (field.name == "ICU_DATA_VERSION_PATH") VersionInfo.ICU_DATA_VERSION_PATH
                else companion.javaClass.getMethod("get" + field.name).invoke(companion)
            assertEquals(field.get(null).toString(), actual.toString(), field.name)
        }
        assertEquals(com.ibm.icu.impl.ICUDataVersion.getDataVersion().toString(),
            io.github.heapy.icu4k.impl.ICUDataVersion.getDataVersion().toString())
        val report = VersionInfo.versionReport()
        assertEquals("CLDR Data Version:      " + com.ibm.icu.util.LocaleData.getCLDRVersion().getVersionString(2, 4), report[4])
        assertEquals("Time Zone Data Version: " + com.ibm.icu.util.TimeZone.getTZDataVersion(), report[5])
    }

    @Test fun matchesUpstreamValuesAndOrdering() {
        val inputs = listOf("", ".", "...", "....", "1..2.", "78.3", "17", "127.255", "128", "255.255.255.255")
        for (input in inputs) {
            val actual = VersionInfo.getInstance(input)
            val expected = JavaVersionInfo.getInstance(input)
            assertEquals(expected.toString(), actual.toString(), input)
            assertEquals(expected.hashCode(), actual.hashCode(), input)
            for (min in 1..4) for (max in min..4) {
                assertEquals(expected.getVersionString(min, max), actual.getVersionString(min, max), input)
            }
            for (other in inputs) {
                val a = actual.compareTo(VersionInfo.getInstance(other))
                val b = expected.compareTo(JavaVersionInfo.getInstance(other))
                assertEquals(b, a, "$input vs $other")
            }
        }
    }
}
