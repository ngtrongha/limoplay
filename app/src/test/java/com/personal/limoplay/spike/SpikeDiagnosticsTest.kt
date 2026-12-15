package com.personal.limoplay.spike

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpikeDiagnosticsTest {

    @Test
    fun resolveModeReturnsSafeModeWhenShizukuInactiveOrDenied() {
        val off = SpikeSnapshot(
            androidSdkInt = 37,
            osDisplay = "HyperOS 4",
            aaCertificateInstalled = true,
            developerOptionsEnabled = false,
            shizukuRunning = false,
            shizukuPermissionGranted = false,
            videoProfile = null,
            audioRoute = AudioRoute.CAR_BLUETOOTH
        )
        assertEquals(OperatingMode.SAFE_MODE, SpikeDiagnostics.resolveMode(off))

        val noPerm = off.copy(
            developerOptionsEnabled = true,
            shizukuRunning = true,
            shizukuPermissionGranted = false
        )
        assertEquals(OperatingMode.SAFE_MODE, SpikeDiagnostics.resolveMode(noPerm))
    }

    @Test
    fun resolveModeReturnsFullModeWhenShizukuRunningAndGranted() {
        val full = SpikeSnapshot(
            androidSdkInt = 37,
            osDisplay = "HyperOS 4",
            aaCertificateInstalled = true,
            developerOptionsEnabled = true,
            shizukuRunning = true,
            shizukuPermissionGranted = true,
            videoProfile = NegotiatedVideoProfile(1280, 720, 30, 160),
            audioRoute = AudioRoute.CAR_BLUETOOTH
        )
        assertEquals(OperatingMode.FULL_MODE, SpikeDiagnostics.resolveMode(full))
    }

    @Test
    fun bankingSafetySummaryReflectsDeveloperOptionsState() {
        val safe = SpikeSnapshot(37, "HyperOS 4", true, false, false, false, null, AudioRoute.CAR_BLUETOOTH)
        val devOn = safe.copy(developerOptionsEnabled = true)

        assertTrue(SpikeDiagnostics.bankingSafetySummary(safe).contains("SAFE"))
        assertTrue(SpikeDiagnostics.bankingSafetySummary(devOn).contains("DEV_OPTIONS_ON"))
    }

    @Test
    fun formatReportHandlesNullAndPresentVideoProfile() {
        val disconnected = SpikeSnapshot(37, "HyperOS 4", false, false, false, false, null, AudioRoute.CAR_BLUETOOTH)
        val reportOff = SpikeDiagnostics.formatReport(disconnected)
        assertTrue(reportOff.contains("API 37"))
        assertTrue(reportOff.contains("SAFE_MODE"))
        assertTrue(reportOff.contains("Video: N/A"))

        val connected = disconnected.copy(
            aaCertificateInstalled = true,
            developerOptionsEnabled = true,
            shizukuRunning = true,
            shizukuPermissionGranted = true,
            videoProfile = NegotiatedVideoProfile(1280, 720, 30, 160),
            audioRoute = AudioRoute.AAP_USB_AUDIO
        )
        val reportOn = SpikeDiagnostics.formatReport(connected)
        assertTrue(reportOn.contains("FULL_MODE"))
        assertTrue(reportOn.contains("1280x720@30fps (160dpi)"))
        assertTrue(reportOn.contains("AAP_USB_AUDIO"))
    }
}
