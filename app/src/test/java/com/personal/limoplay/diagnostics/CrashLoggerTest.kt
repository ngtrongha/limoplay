package com.personal.limoplay.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CrashLoggerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun writeCrashPrunesBeyondMaxFilesAndTracksUnviewed() {
        val dir = tempFolder.newFolder("crashes")
        val store = CrashLogStore(dir, maxCrashFiles = 3, maxErrorLines = 5)

        repeat(5) { idx ->
            store.writeCrash(
                threadName = "main",
                throwable = IllegalStateException("boom-$idx"),
                deviceHeader = "Xiaomi HyperOS 4",
                nowMs = 1_700_000_000_000L + idx * 1000L
            )
        }

        val files = store.listCrashFiles()
        assertEquals(3, files.size)
        val latest = files.first()
        assertTrue(latest.readText().contains("boom-4"))
        assertTrue(store.hasUnviewedCrash(null))
        assertFalse(store.hasUnviewedCrash(latest.name))
    }

    @Test
    fun recordErrorKeepsRingBufferWithinMaxLines() {
        val dir = tempFolder.newFolder("errors")
        val store = CrashLogStore(dir, maxCrashFiles = 5, maxErrorLines = 3)

        repeat(5) { idx ->
            store.recordError("YouTube", "fail-$idx", RuntimeException("io-$idx"), nowMs = 1_700_000_000_000L + idx)
        }

        val lines = store.readRecentErrors().trim().lines()
        assertEquals(3, lines.size)
        assertTrue(lines[0].contains("fail-2"))
        assertTrue(lines[2].contains("fail-4"))
    }
}
