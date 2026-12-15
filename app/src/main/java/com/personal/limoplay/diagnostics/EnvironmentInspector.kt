package com.personal.limoplay.diagnostics

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import com.personal.limoplay.settings.LimoPlaySettings
import com.personal.limoplay.spike.NegotiatedVideoProfile
import com.personal.limoplay.spike.SpikeDiagnostics
import com.personal.limoplay.spike.SpikeSnapshot
import net.prototux.aare.cert.CertificateStore
import net.prototux.aare.privileged.Privileged

data class EnvironmentStatus(
    val developerOptionsEnabled: Boolean,
    val adbEnabled: Boolean,
    val wirelessAdbEnabled: Boolean,
    val shizukuRunning: Boolean,
    val shizukuPermissionGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val aaGoogleCertInstalled: Boolean,
    val hyperOsVersion: String
)

/**
 * Reads runtime HyperOS 4 / Android 17 / Shizuku / Developer Options status safely.
 */
object EnvironmentInspector {

    fun inspect(context: Context): EnvironmentStatus {
        val cr = context.contentResolver
        val devOn = runCatching {
            AndroidSettings.Global.getInt(cr, AndroidSettings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)
        val adbOn = runCatching {
            AndroidSettings.Global.getInt(cr, AndroidSettings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val wifiAdbOn = runCatching {
            AndroidSettings.Global.getInt(cr, "adb_wifi_enabled", 0) == 1
        }.getOrDefault(false)
        val priv = runCatching { Privileged.now(context) }.getOrNull()
        val pm = context.getSystemService(PowerManager::class.java)
        val batteryOk = runCatching {
            pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        }.getOrDefault(false)
        val certOk = runCatching { CertificateStore(context).hasGoogleCertificate() }.getOrDefault(false)
        val hyperOs = readSystemProperty("ro.miui.ui.version.name")
            .ifBlank { Build.DISPLAY.orEmpty() }
            .ifBlank { "Android ${Build.VERSION.RELEASE}" }

        return EnvironmentStatus(
            developerOptionsEnabled = devOn,
            adbEnabled = adbOn,
            wirelessAdbEnabled = wifiAdbOn,
            shizukuRunning = priv?.shizukuRunning == true,
            shizukuPermissionGranted = priv?.shizukuPermission == true,
            batteryUnrestricted = batteryOk,
            aaGoogleCertInstalled = certOk,
            hyperOsVersion = hyperOs
        )
    }

    fun buildSpikeSnapshot(
        context: Context,
        videoProfile: NegotiatedVideoProfile? = null
    ): SpikeSnapshot {
        val env = inspect(context)
        val settings = LimoPlaySettings(context)
        return SpikeSnapshot(
            androidSdkInt = Build.VERSION.SDK_INT,
            osDisplay = env.hyperOsVersion,
            aaCertificateInstalled = env.aaGoogleCertInstalled,
            developerOptionsEnabled = env.developerOptionsEnabled,
            shizukuRunning = env.shizukuRunning,
            shizukuPermissionGranted = env.shizukuPermissionGranted,
            videoProfile = videoProfile,
            audioRoute = settings.audioRoute
        )
    }

    fun formatEnvironmentSummary(
        context: Context,
        videoProfile: NegotiatedVideoProfile? = null
    ): String {
        val env = inspect(context)
        val spike = buildSpikeSnapshot(context, videoProfile)
        return buildString {
            appendLine("=== LimoPlay Environment Summary ===")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("OS: ${env.hyperOsVersion} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("DeveloperOptions=${env.developerOptionsEnabled}, ADB=${env.adbEnabled}, WirelessADB=${env.wirelessAdbEnabled}")
            appendLine("ShizukuRunning=${env.shizukuRunning}, ShizukuGranted=${env.shizukuPermissionGranted}")
            appendLine("BatteryUnrestricted=${env.batteryUnrestricted}, GoogleAACert=${env.aaGoogleCertInstalled}")
            appendLine()
            appendLine("=== Spike Diagnostics ===")
            appendLine(SpikeDiagnostics.formatReport(spike))
            appendLine()
            appendLine("=== LimoPlay Settings ===")
            append(LimoPlaySettings(context).exportNonSensitiveSummary())
        }
    }

    private fun readSystemProperty(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val get = clazz.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, key, "") as? String).orEmpty()
        }.getOrDefault("")
    }
}
