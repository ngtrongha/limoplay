package com.personal.limoplay

import net.prototux.aare.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LimoPlayManifestAndConfigTest {

    private fun readManifest(): String {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        )
        val manifest = candidates.firstOrNull { it.exists() }
            ?: error("AndroidManifest.xml not found from ${File(".").absolutePath}")
        return manifest.readText(Charsets.UTF_8)
    }

    @Test
    fun applicationIdAndUpdateCheckMatchLimoPlaySpec() {
        assertEquals("com.personal.limoplay", BuildConfig.APPLICATION_ID)
        assertFalse(BuildConfig.UPDATE_CHECK)
    }

    @Test
    fun manifestDeclaresNoAccessibilityService() {
        val xml = readManifest()
        assertFalse("AccessibilityService must not be declared", xml.contains("BIND_ACCESSIBILITY_SERVICE"))
        assertFalse("AccessibilityService intent-filter must not exist", xml.contains("android.accessibilityservice.AccessibilityService"))
        assertFalse("MirrorTouchService must be removed from manifest", xml.contains("MirrorTouchService"))
    }

    @Test
    fun manifestDoesNotDeclareTemplateRendererPermission() {
        val xml = readManifest()
        val declaresTemplateRenderer = Regex(
            "<permission\\b[^>]*android\\.car\\.permission\\.TEMPLATE_RENDERER",
            RegexOption.DOT_MATCHES_ALL
        ).containsMatchIn(xml)
        assertFalse(
            "Declaring <permission TEMPLATE_RENDERER> causes INSTALL_FAILED_DUPLICATE_PERMISSION (-112) on HyperOS",
            declaresTemplateRenderer
        )
    }

    @Test
    fun manifestUsesDynamicProviderAuthorities() {
        val xml = readManifest()
        assertFalse("Hardcoded AARE authority conflicts with parallel installs", xml.contains("android:authorities=\"net.prototux.aare.car\""))
        assertTrue(xml.contains("android:authorities=\"\${applicationId}.car\""))
        assertTrue(xml.contains("android:authorities=\"\${applicationId}.shizuku\""))
        assertTrue(xml.contains("android:authorities=\"\${applicationId}.fileprovider\""))
        assertTrue(xml.contains("com.personal.limoplay.phone.OledDimmerActivity"))
        assertTrue(xml.contains("com.personal.limoplay.banking.BankingModeTileService"))
        assertTrue(xml.contains("com.personal.limoplay.banking.BankingModeWidgetProvider"))
    }

    @Test
    fun manifestKeepsAndroid17AndMediaPlaybackPermissions() {
        val xml = readManifest()
        assertTrue(xml.contains("android.permission.ACCESS_LOCAL_NETWORK"))
        assertTrue(xml.contains("android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE"))
        assertTrue(xml.contains("android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"))
        assertTrue(xml.contains("android.permission.WRITE_SECURE_SETTINGS"))
    }

    @Test
    fun uiNeverPromptsToEnableAccessibility() {
        val mainCandidates = listOf(
            File("src/main/java/net/prototux/aare/ui/MainActivity.kt"),
            File("app/src/main/java/net/prototux/aare/ui/MainActivity.kt")
        )
        val mirrorCandidates = listOf(
            File("src/main/java/net/prototux/aare/mirror/MirrorScreen.kt"),
            File("app/src/main/java/net/prototux/aare/mirror/MirrorScreen.kt")
        )
        val mainActivity = mainCandidates.first { it.exists() }.readText(Charsets.UTF_8)
        val mirrorScreen = mirrorCandidates.first { it.exists() }.readText(Charsets.UTF_8)

        assertFalse(mainActivity.contains("Capability.ACCESSIBILITY_TOUCH"))
        assertFalse(mirrorScreen.contains("mirror_need_accessibility"))
        assertFalse(mirrorScreen.contains("mirror_driving_no_accessibility"))
    }
}
