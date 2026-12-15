package com.personal.limoplay.ui.plugin

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import com.personal.limoplay.map.AlertType
import com.personal.limoplay.settings.DockPosition
import com.personal.limoplay.settings.PlateType
import com.personal.limoplay.settings.SplitLayoutKind
import com.personal.limoplay.spike.OperatingMode

enum class CarSectionDestination {
    DASHBOARD,
    YOUTUBE,
    MAP,
    SPLIT_APPS
}

@Immutable
data class LimoCarUiState(
    val operatingMode: OperatingMode = OperatingMode.SAFE_MODE,
    val destination: CarSectionDestination = CarSectionDestination.DASHBOARD,
    val isNight: Boolean = true,
    val activeDashboardId: String = "vip_showroom",
    val dockPosition: DockPosition = DockPosition.BOTTOM,
    val splitLayout: SplitLayoutKind = SplitLayoutKind.SPLIT_65_35,
    val speedKmh: Int = 0,
    val speedLimitKmh: Int? = null,
    val isOverSpeed: Boolean = false,
    val nearestCameraLabel: String? = null,
    val nearestCameraDistM: Int? = null,
    val tripDistanceKm: Float = 0f,
    val tripDurationMin: Int = 0,
    val weatherTempC: Int? = null,
    val weatherCondition: String? = null,
    val showWeather: Boolean = true,
    val clockText: String = "00:00",
    val batteryPercent: Int = 100,
    val wifiConnected: Boolean = false,
    val licensePlateText: String = "30K-888.88",
    val licensePlateType: PlateType = PlateType.WHITE_PERSONAL,
    val carDisplayName: String = "VinFast Limo Green",
    val carImageUri: String? = null,
    val wallpaperUri: String? = null,
    val nowPlayingTitle: String = "Chưa phát nhạc",
    val nowPlayingArtist: String = "LimoPlay Media",
    val isPlaying: Boolean = false,
    val albumArt: Bitmap? = null,
    val activeSlotPackages: Map<Int, String> = emptyMap(),
    val appDrawerOpen: Boolean = false,
    val targetSlotForDrawer: Int? = null,
    val noticeBanner: String? = null
)

interface LimoCarActions {
    fun openDestination(dest: CarSectionDestination)
    fun switchDashboard(dashboardId: String)
    fun cycleSplitLayout()
    fun selectSplitLayout(kind: SplitLayoutKind)
    fun toggleDayNight()
    fun mediaPlayPause()
    fun mediaNext()
    fun mediaPrevious()
    fun openAppDrawer(slotId: Int?)
    fun closeAppDrawer()
    fun assignAppToSlot(slotId: Int, packageName: String)
    fun sendBack()
    fun pinAlertPoint(type: AlertType, speedLimitKmh: Int?)
    fun dismissNotice()
}
