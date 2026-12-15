package com.personal.limoplay.spike

enum class OperatingMode {
    SAFE_MODE,
    FULL_MODE
}

enum class AudioRoute {
    CAR_BLUETOOTH,
    AAP_USB_AUDIO
}

data class NegotiatedVideoProfile(
    val widthPx: Int,
    val heightPx: Int,
    val fps: Int,
    val dpi: Int
)

data class SpikeSnapshot(
    val androidSdkInt: Int,
    val osDisplay: String,
    val aaCertificateInstalled: Boolean,
    val developerOptionsEnabled: Boolean,
    val shizukuRunning: Boolean,
    val shizukuPermissionGranted: Boolean,
    val videoProfile: NegotiatedVideoProfile?,
    val audioRoute: AudioRoute
)

/**
 * Pure-Kotlin diagnostic model and report formatter for Phase 0 hardware spike verification
 * on Xiaomi HyperOS 4 (Android 17) + VinFast Limo Green.
 */
object SpikeDiagnostics {

    fun resolveMode(snapshot: SpikeSnapshot): OperatingMode {
        return if (snapshot.shizukuRunning && snapshot.shizukuPermissionGranted) {
            OperatingMode.FULL_MODE
        } else {
            OperatingMode.SAFE_MODE
        }
    }

    fun bankingSafetySummary(snapshot: SpikeSnapshot): String {
        return if (!snapshot.developerOptionsEnabled) {
            "SAFE (Developer Options OFF)"
        } else {
            "DEV_OPTIONS_ON (Turn OFF before opening Banking/VNeID)"
        }
    }

    fun formatReport(snapshot: SpikeSnapshot): String {
        val mode = resolveMode(snapshot)
        val videoLine = snapshot.videoProfile?.let {
            "${it.widthPx}x${it.heightPx}@${it.fps}fps (${it.dpi}dpi)"
        } ?: "N/A"
        return buildString {
            appendLine("OS: ${snapshot.osDisplay.ifBlank { "Unknown" }} (API ${snapshot.androidSdkInt})")
            appendLine("Mode: ${mode.name}")
            appendLine("Banking: ${bankingSafetySummary(snapshot)}")
            appendLine("AA Certificate: ${if (snapshot.aaCertificateInstalled) "INSTALLED" else "MISSING"}")
            appendLine("Video: $videoLine")
            append("Audio: ${snapshot.audioRoute.name}")
        }
    }
}
