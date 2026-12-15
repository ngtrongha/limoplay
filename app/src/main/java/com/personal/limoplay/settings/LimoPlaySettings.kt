package com.personal.limoplay.settings

import android.content.Context
import android.content.SharedPreferences
import com.personal.limoplay.spike.AudioRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class DockPosition(val id: String) {
    BOTTOM("bottom"),
    LEFT("left");

    companion object {
        fun fromId(id: String?): DockPosition = entries.firstOrNull { it.id == id } ?: BOTTOM
    }
}

enum class DayNightPolicy(val id: String) {
    AUTO_CAR_OR_CLOCK("auto"),
    FORCE_DAY("day"),
    FORCE_NIGHT("night");

    companion object {
        fun fromId(id: String?): DayNightPolicy = entries.firstOrNull { it.id == id } ?: AUTO_CAR_OR_CLOCK
    }
}

enum class PlateType(val id: String) {
    WHITE_PERSONAL("white"),
    YELLOW_SERVICE("yellow");

    companion object {
        fun fromId(id: String?): PlateType = entries.firstOrNull { it.id == id } ?: WHITE_PERSONAL
    }
}

enum class SplitLayoutKind(val id: String, val slotCount: Int, val label: String) {
    SINGLE("single", 1, "1 ô toàn màn"),
    SPLIT_65_35("split_65_35", 2, "2 ô (65 / 35)"),
    SPLIT_50_50("split_50_50", 2, "2 ô (50 / 50)"),
    TRIPLE("triple", 3, "3 ô (1 lớn + 2 nhỏ)"),
    QUAD("quad", 4, "4 ô (2 × 2)");

    fun next(): SplitLayoutKind {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }

    companion object {
        fun fromId(id: String?): SplitLayoutKind = entries.firstOrNull { it.id == id } ?: SPLIT_65_35
    }
}

enum class VideoQualityPreset(val id: String, val maxHeightPx: Int, val bitrateBps: Int, val label: String) {
    HD_720P_30("720p30", 720, 4_500_000, "1280×720 @ 30fps (Mát máy)"),
    FHD_1080P_30("1080p30", 1080, 6_000_000, "1920×1080 @ 30fps (Nét cao)");

    companion object {
        fun fromId(id: String?): VideoQualityPreset = entries.firstOrNull { it.id == id } ?: HD_720P_30
    }
}

object LimoPlaySlotCodec {
    fun decodeSlotPackages(json: String?): Map<Int, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val slotId = k.toIntOrNull() ?: continue
                    val pkg = obj.optString(k, "").trim()
                    if (pkg.isNotEmpty()) put(slotId, pkg)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeSlotPackages(map: Map<Int, String>): String {
        val obj = JSONObject()
        map.toSortedMap().forEach { (slotId, pkg) ->
            if (pkg.isNotBlank()) obj.put(slotId.toString(), pkg.trim())
        }
        return obj.toString()
    }
}

/**
 * Isolated preferences store for LimoPlay (`limoplay_settings`) so upstream AARE's
 * `Settings.kt` & `SettingsBackupTest` remain untouched and passing.
 */
class LimoPlaySettings(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(v) = edit { putBoolean(KEY_ENABLED, v) }

    var activeDashboardId: String
        get() = prefs.getString(KEY_DASHBOARD_ID, DEFAULT_DASHBOARD_ID) ?: DEFAULT_DASHBOARD_ID
        set(v) = edit { putString(KEY_DASHBOARD_ID, v) }

    var dockPosition: DockPosition
        get() = DockPosition.fromId(prefs.getString(KEY_DOCK_POSITION, DockPosition.BOTTOM.id))
        set(v) = edit { putString(KEY_DOCK_POSITION, v.id) }

    var dayNightPolicy: DayNightPolicy
        get() = DayNightPolicy.fromId(prefs.getString(KEY_DAY_NIGHT_POLICY, DayNightPolicy.AUTO_CAR_OR_CLOCK.id))
        set(v) = edit { putString(KEY_DAY_NIGHT_POLICY, v.id) }

    var splitLayout: SplitLayoutKind
        get() = SplitLayoutKind.fromId(prefs.getString(KEY_SPLIT_LAYOUT, SplitLayoutKind.SPLIT_65_35.id))
        set(v) = edit { putString(KEY_SPLIT_LAYOUT, v.id) }

    var splitViewActive: Boolean
        get() = prefs.getBoolean(KEY_SPLIT_VIEW_ACTIVE, false)
        set(v) = edit { putBoolean(KEY_SPLIT_VIEW_ACTIVE, v) }

    var vipCenterPackage: String?
        get() = prefs.getString(KEY_VIP_CENTER_PKG, null)?.takeIf { it.isNotBlank() }
        set(v) = edit { putString(KEY_VIP_CENTER_PKG, v?.trim().orEmpty()) }

    var vipRightPackage: String?
        get() = prefs.getString(KEY_VIP_RIGHT_PKG, null)?.takeIf { it.isNotBlank() }
        set(v) = edit { putString(KEY_VIP_RIGHT_PKG, v?.trim().orEmpty()) }

    var licensePlateText: String
        get() = prefs.getString(KEY_PLATE_TEXT, DEFAULT_PLATE) ?: DEFAULT_PLATE
        set(v) = edit { putString(KEY_PLATE_TEXT, v.trim().uppercase().ifEmpty { DEFAULT_PLATE }) }

    var licensePlateType: PlateType
        get() = PlateType.fromId(prefs.getString(KEY_PLATE_TYPE, PlateType.WHITE_PERSONAL.id))
        set(v) = edit { putString(KEY_PLATE_TYPE, v.id) }

    var carDisplayName: String
        get() = prefs.getString(KEY_CAR_NAME, DEFAULT_CAR_NAME) ?: DEFAULT_CAR_NAME
        set(v) = edit { putString(KEY_CAR_NAME, v.trim().ifEmpty { DEFAULT_CAR_NAME }) }

    var carImageUri: String?
        get() = prefs.getString(KEY_CAR_IMAGE_URI, null)?.takeIf { it.isNotBlank() }
        set(v) = edit { putString(KEY_CAR_IMAGE_URI, v.orEmpty()) }

    var wallpaperUri: String?
        get() = prefs.getString(KEY_WALLPAPER_URI, null)?.takeIf { it.isNotBlank() }
        set(v) = edit { putString(KEY_WALLPAPER_URI, v.orEmpty()) }

    var showWeather: Boolean
        get() = prefs.getBoolean(KEY_SHOW_WEATHER, true)
        set(v) = edit { putBoolean(KEY_SHOW_WEATHER, v) }

    var speedWarningOffsetKmh: Int
        get() = prefs.getInt(KEY_SPEED_OFFSET_KMH, 5).coerceIn(0, 15)
        set(v) = edit { putInt(KEY_SPEED_OFFSET_KMH, v.coerceIn(0, 15)) }

    var cameraAlertDistanceM: Int
        get() = prefs.getInt(KEY_CAMERA_ALERT_DIST_M, 500).coerceIn(200, 1000)
        set(v) = edit { putInt(KEY_CAMERA_ALERT_DIST_M, v.coerceIn(200, 1000)) }

    var voiceAlertsEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOICE_ALERTS, true)
        set(v) = edit { putBoolean(KEY_VOICE_ALERTS, v) }

    var oledDimmerEnabled: Boolean
        get() = prefs.getBoolean(KEY_OLED_DIMMER, true)
        set(v) = edit { putBoolean(KEY_OLED_DIMMER, v) }

    var videoQualityPreset: VideoQualityPreset
        get() = VideoQualityPreset.fromId(prefs.getString(KEY_VIDEO_QUALITY, VideoQualityPreset.HD_720P_30.id))
        set(v) = edit { putString(KEY_VIDEO_QUALITY, v.id) }

    var audioRoute: AudioRoute
        get() = AudioRoute.entries.firstOrNull { it.name == prefs.getString(KEY_AUDIO_ROUTE, AudioRoute.CAR_BLUETOOTH.name) }
            ?: AudioRoute.CAR_BLUETOOTH
        set(v) = edit { putString(KEY_AUDIO_ROUTE, v.name) }

    var lastViewedCrashFile: String?
        get() = prefs.getString(KEY_LAST_VIEWED_CRASH, null)?.takeIf { it.isNotBlank() }
        set(v) = edit { putString(KEY_LAST_VIEWED_CRASH, v.orEmpty()) }

    var pendingYouTubeQuery: String?
        get() = prefs.getString(KEY_PENDING_YT_QUERY, null)?.takeIf { it.isNotBlank() }
        set(v) = edit { putString(KEY_PENDING_YT_QUERY, v.orEmpty()) }

    fun allSlotPackages(): Map<Int, String> =
        LimoPlaySlotCodec.decodeSlotPackages(prefs.getString(KEY_SLOT_PACKAGES, null))

    fun slotPackage(slotId: Int): String? = allSlotPackages()[slotId]

    fun setSlotPackage(slotId: Int, packageName: String?) {
        val next = allSlotPackages().toMutableMap()
        if (packageName.isNullOrBlank()) next.remove(slotId) else next[slotId] = packageName.trim()
        edit { putString(KEY_SLOT_PACKAGES, LimoPlaySlotCodec.encodeSlotPackages(next)) }
    }

    fun exportNonSensitiveSummary(): String = buildString {
        appendLine("limoplay.enabled=$enabled")
        appendLine("dashboard=$activeDashboardId, dock=${dockPosition.id}, dayNight=${dayNightPolicy.id}")
        appendLine("splitLayout=${splitLayout.id}, splitActive=$splitViewActive")
        appendLine("video=${videoQualityPreset.id}, audio=${audioRoute.name}, oledDimmer=$oledDimmerEnabled")
        appendLine("speedOffset=+$speedWarningOffsetKmh km/h, cameraDist=${cameraAlertDistanceM}m, voiceAlerts=$voiceAlertsEnabled")
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    private inline fun edit(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
        bumpVersion(prefs)
    }

    companion object {
        const val PREFS_NAME = "limoplay_settings"
        const val DEFAULT_DASHBOARD_ID = "vip_showroom"
        const val DEFAULT_PLATE = "30K-888.88"
        const val DEFAULT_CAR_NAME = "VinFast Limo Green"

        private const val KEY_ENABLED = "limo_enabled"
        private const val KEY_DASHBOARD_ID = "limo_dashboard_id"
        private const val KEY_DOCK_POSITION = "limo_dock_position"
        private const val KEY_DAY_NIGHT_POLICY = "limo_day_night_policy"
        private const val KEY_SPLIT_LAYOUT = "limo_split_layout"
        private const val KEY_SPLIT_VIEW_ACTIVE = "limo_split_view_active"
        private const val KEY_SLOT_PACKAGES = "limo_slot_packages"
        private const val KEY_VIP_CENTER_PKG = "limo_vip_center_pkg"
        private const val KEY_VIP_RIGHT_PKG = "limo_vip_right_pkg"
        private const val KEY_PLATE_TEXT = "limo_plate_text"
        private const val KEY_PLATE_TYPE = "limo_plate_type"
        private const val KEY_CAR_NAME = "limo_car_name"
        private const val KEY_CAR_IMAGE_URI = "limo_car_image_uri"
        private const val KEY_WALLPAPER_URI = "limo_wallpaper_uri"
        private const val KEY_SHOW_WEATHER = "limo_show_weather"
        private const val KEY_SPEED_OFFSET_KMH = "limo_speed_offset_kmh"
        private const val KEY_CAMERA_ALERT_DIST_M = "limo_camera_alert_dist_m"
        private const val KEY_VOICE_ALERTS = "limo_voice_alerts"
        private const val KEY_OLED_DIMMER = "limo_oled_dimmer"
        private const val KEY_VIDEO_QUALITY = "limo_video_quality"
        private const val KEY_AUDIO_ROUTE = "limo_audio_route"
        private const val KEY_LAST_VIEWED_CRASH = "limo_last_viewed_crash"
        private const val KEY_PENDING_YT_QUERY = "limo_pending_yt_query"

        private val _changes = MutableStateFlow(0L)
        val changes: StateFlow<Long> = _changes.asStateFlow()

        private fun bumpVersion(@Suppress("UNUSED_PARAMETER") prefs: SharedPreferences) {
            _changes.value = _changes.value + 1L
        }
    }
}
