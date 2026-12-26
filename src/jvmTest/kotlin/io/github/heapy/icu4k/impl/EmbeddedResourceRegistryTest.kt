package io.github.heapy.icu4k.impl

import java.io.File
import java.util.jar.JarFile
import kotlin.test.*

class EmbeddedResourceRegistryTest {
    @Test fun manifestResourcesHaveBytesAndRegistryEntries() {
        val text = File("data/manifest.json").readText()
        val names = Regex("\"name\"\\s*:\\s*\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }.toList()
        assertTrue(names.isNotEmpty())
        assertEquals(names.size, names.distinct().size)
        for ((folder, entries) in names.groupBy { it.substringBeforeLast('/', "") }) {
            val files = mutableSetOf<String>()
            ICUData.visitResources(ICUData.ICU_BASE_NAME + "/" + if (folder.isEmpty()) "" else "$folder/") { files.add(it) }
            assertEquals(entries.map { it.substringAfterLast('/') }.toSet(), files, folder)
            for (name in entries) {
                assertTrue(ICUData.exists(name), "$name exists")
                assertNotNull(ICUData.getBytes(name), "$name bytes")
            }
        }
    }

    @Test fun everyPackagedResourceMatchesThePinnedRuntimeJars() {
        val prefix = com.ibm.icu.impl.ICUData.ICU_BASE_NAME + "/"
        val sources = listOf(com.ibm.icu.impl.ICUData::class.java, com.ibm.icu.charset.CharsetICU::class.java)
        for (source in sources) {
            JarFile(File(source.protectionDomain.codeSource.location.toURI())).use { jar ->
                val resources = jar.entries().asSequence().filter { !it.isDirectory && it.name.startsWith(prefix) }
                var count = 0
                for (entry in resources) {
                    val expected = jar.getInputStream(entry).use { it.readBytes() }
                    val actual = assertNotNull(ICUData.getBytes(entry.name), entry.name)
                    assertTrue(expected.contentEquals(actual), entry.name)
                    count++
                }
                assertTrue(count > 0, source.name)
            }
        }
    }
}
