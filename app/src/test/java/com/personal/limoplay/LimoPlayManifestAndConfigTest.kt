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
    fun manifestUsesDynamicProviderAuthorities() {
        val xml = readManifest()
        assertFalse("Hardcoded AARE authority conflicts with parallel installs", xml.contains("android:authorities=\"net.prototux.aare.car\""))
        assertTrue(xml.contains("android:authorities=\"\${applicationId}.car\""))
        assertTrue(xml.contains("android:authorities=\"\${applicationId}.shizuku\""))
    }

    @Test
    fun manifestKeepsAndroid17AndMediaPlaybackPermissions() {
        val xml = readManifest()
        assertTrue(xml.contains("android.permission.ACCESS_LOCAL_NETWORK"))
        assertTrue(xml.contains("android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE"))
        assertTrue(xml.contains("android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"))
    }
}
