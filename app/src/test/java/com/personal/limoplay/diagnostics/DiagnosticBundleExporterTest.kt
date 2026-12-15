package com.personal.limoplay.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class DiagnosticBundleExporterTest {

    @Test
    fun writeZipBundleProducesValidReadableArchive() {
        val baos = ByteArrayOutputStream()
        val input = mapOf(
            "summary.txt" to "OS: HyperOS 4 (API 37)".toByteArray(Charsets.UTF_8),
            "crashes/crash-1.log" to "IllegalStateException: test".toByteArray(Charsets.UTF_8),
            "logcat-tail.txt" to "I/LimoPlay: ready".toByteArray(Charsets.UTF_8)
        )

        DiagnosticBundleExporter.writeZipBundle(baos, input)

        val readBack = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                readBack[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                zis.closeEntry()
            }
        }

        assertEquals(3, readBack.size)
        assertTrue(readBack.containsKey("summary.txt"))
        assertTrue(readBack.containsKey("crashes/crash-1.log"))
        assertEquals("I/LimoPlay: ready", readBack["logcat-tail.txt"])
    }
}
