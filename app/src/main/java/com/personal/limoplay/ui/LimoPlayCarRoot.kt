package com.personal.limoplay.ui

import android.Manifest
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import com.personal.limoplay.map.AlertType
import com.personal.limoplay.map.MapLibreCarView
import com.personal.limoplay.map.SpeedAlertEngine
import com.personal.limoplay.map.SpeedAlertPoint
import com.personal.limoplay.map.SpeedAlertState
import com.personal.limoplay.map.SpeedAlertStore
import com.personal.limoplay.map.VoiceAlertPlayer
import com.personal.limoplay.multiapp.CarAppDrawerOverlay
import com.personal.limoplay.multiapp.MultiAppSlotView
import com.personal.limoplay.multiapp.MultiSlotManager
import com.personal.limoplay.multiapp.SplitLayoutSpec
import com.personal.limoplay.settings.DayNightPolicy
import com.personal.limoplay.settings.DockPosition
import com.personal.limoplay.settings.LimoPlaySettings
import com.personal.limoplay.settings.SplitLayoutKind
import com.personal.limoplay.spike.OperatingMode
import com.personal.limoplay.ui.plugin.CarSectionDestination
import com.personal.limoplay.ui.plugin.DashboardRegistry
import com.personal.limoplay.ui.plugin.DayNightResolver
import com.personal.limoplay.ui.plugin.LimoCarActions
import com.personal.limoplay.ui.plugin.LimoCarUiState
import com.personal.limoplay.ui.plugin.WidgetRegistry
import com.personal.limoplay.ui.tokens.LimoCarTheme
import com.personal.limoplay.ui.tokens.LocalLimoTokens
import com.personal.limoplay.youtube.YouTubeCarScreen
import com.personal.limoplay.youtube.YouTubePlayerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.prototux.aare.car.CarData
import net.prototux.aare.host.CarRuntime
import net.prototux.aare.privileged.Privileged
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Top-level LimoPlay Car UI hosted inside AARE's ProjectionDisplay / CarPreviewActivity.
 * Coordinates SAFE_MODE (native plugin dashboards + YouTube + MapLibre SpeedAlertEngine)
 * and FULL_MODE (1..4 Shizuku VirtualDisplays) seamlessly.
 */
@Composable
fun LimoPlayCarRoot(
    runtime: CarRuntime,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = remember(context) { LimoPlaySettings(context) }
    val settingsVersion by LimoPlaySettings.changes.collectAsState()

    val privState by Privileged.state.collectAsState()
    val carData by CarData.state.collectAsState()

    val multiSlotManager = remember(context) { MultiSlotManager(context) }
    val ytController = remember(context) { YouTubePlayerController(context) }
    val alertStore = remember(context) { SpeedAlertStore(context) }
    val alertEngine = remember { SpeedAlertEngine() }
    val voiceAlert = remember(context) { VoiceAlertPlayer(context) }

    val operatingMode by multiSlotManager.mode.collectAsState()
    val fallbackNotice by multiSlotManager.fallbackNotice.collectAsState()
    val ytState by ytController.state.collectAsState()

    var destination by remember { mutableStateOf(CarSectionDestination.DASHBOARD) }
    var appDrawerOpen by remember { mutableStateOf(false) }
    var drawerTargetSlot by remember { mutableStateOf<Int?>(null) }
    var manualNightOverride by remember { mutableStateOf<Boolean?>(null) }
    var clockText by remember { mutableStateOf(formatClockNow()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context)) }
    var wifiOn by remember { mutableStateOf(isWifiConnected(context)) }
    var alertState by remember { mutableStateOf(SpeedAlertState()) }
    var localNotice by remember { mutableStateOf<String?>(null) }
    val sessionStartMs = remember { System.currentTimeMillis() }
    var tripDurationMin by remember { mutableIntStateOf(0) }
    var tripDistanceMeters by remember { mutableFloatStateOf(0f) }
    var lastTripLoc by remember { mutableStateOf<Location?>(null) }
    var liveLocation by remember { mutableStateOf<Location?>(runtime.carLocation) }
    val uiScope = rememberCoroutineScope()

    // Sync Shizuku availability -> SAFE_MODE / FULL_MODE
    LaunchedEffect(privState.shizukuReady) {
        multiSlotManager.refreshPrivilegedState()
    }

    // Observe AAP carLocation (non-Compose volatile) with phone GPS fallback every 1s
    LaunchedEffect(Unit) {
        val locMgr = context.getSystemService(LocationManager::class.java)
        while (true) {
            val aapLoc = runtime.carLocation
            val resolved = if (aapLoc != null) {
                aapLoc
            } else if (
                context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            ) {
                runCatching {
                    locMgr?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                        ?: locMgr?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                }.getOrNull()
            } else null
            if (resolved != null) {
                liveLocation = resolved
            }
            delay(1_000L)
        }
    }

    // Consume pending YouTube search/URL pushed from the phone settings screen
    LaunchedEffect(settingsVersion) {
        val pending = settings.pendingYouTubeQuery
        if (!pending.isNullOrBlank()) {
            settings.pendingYouTubeQuery = null
            ytController.search(pending)
            if (operatingMode == OperatingMode.SAFE_MODE) {
                destination = CarSectionDestination.YOUTUBE
            }
        }
    }

    // Periodic clock, battery & connectivity refresh
    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatClockNow()
            batteryPct = readBatteryPercent(context)
            wifiOn = isWifiConnected(context)
            tripDurationMin = ((System.currentTimeMillis() - sessionStartMs) / 60_000L).toInt().coerceAtLeast(0)
            delay(15_000L)
        }
    }

    val carLocation = liveLocation
    LaunchedEffect(carLocation) {
        if (carLocation != null) {
            val delta = lastTripLoc?.distanceTo(carLocation) ?: 0f
            if (delta in 1f..500f) {
                tripDistanceMeters += delta
            }
            lastTripLoc = carLocation
        }
    }
    val speedKmh = remember(carData.speed, carLocation) {
        val fromCar = carData.speed?.value?.metersPerSecond?.times(3.6f)?.roundToInt()
        val fromLoc = if (carLocation != null && carLocation.hasSpeed()) (carLocation.speed * 3.6f).roundToInt() else null
        fromCar ?: fromLoc ?: 0
    }
    val lat = carLocation?.latitude
    val lon = carLocation?.longitude
    val bearing = if (carLocation != null && carLocation.hasBearing()) carLocation.bearing.toDouble() else runtime.carHeading?.toDouble()

    // Evaluate nearby speed limits & cameras whenever GPS or speed updates (SQLite on Dispatchers.IO)
    LaunchedEffect(lat, lon, speedKmh, settingsVersion) {
        if (lat != null && lon != null) {
            val evaluated = withContext(Dispatchers.IO) {
                val nearby = alertStore.queryNearby(lat, lon)
                alertEngine.evaluate(
                    lat = lat,
                    lon = lon,
                    bearingDeg = bearing,
                    speedKmh = speedKmh,
                    nearbyPoints = nearby,
                    offsetKmh = settings.speedWarningOffsetKmh,
                    cameraAlertDistM = settings.cameraAlertDistanceM
                )
            }
            alertState = evaluated
            if (evaluated.shouldAnnounce && settings.voiceAlertsEnabled && evaluated.announcementText != null) {
                voiceAlert.speak(evaluated.announcementText)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            multiSlotManager.stopAll()
            ytController.release()
            voiceAlert.release()
            alertStore.close()
        }
    }

    @Suppress("UNUSED_EXPRESSION") settingsVersion
    val activeDashboardId = settings.activeDashboardId
    val dockPosition = settings.dockPosition
    val splitLayout = settings.splitLayout
    val carNightSensor = carData.nightMode?.value
    val isNight = manualNightOverride ?: DayNightResolver.resolveNight(
        policy = settings.dayNightPolicy,
        carNightSensor = carNightSensor
    )

    val latestIsNight by rememberUpdatedState(isNight)
    val latestDestination by rememberUpdatedState(destination)
    val latestOperatingMode by rememberUpdatedState(operatingMode)
    val latestYtState by rememberUpdatedState(ytState)
    val latestLat by rememberUpdatedState(lat)
    val latestLon by rememberUpdatedState(lon)
    val latestBearing by rememberUpdatedState(bearing)

    val actions = remember(context, multiSlotManager, ytController, alertStore, runtime, uiScope) {
        object : LimoCarActions {
            override fun openDestination(dest: CarSectionDestination) {
                destination = dest
                appDrawerOpen = false
                if (dest == CarSectionDestination.SPLIT_APPS) {
                    settings.splitViewActive = true
                }
            }

            override fun switchDashboard(dashboardId: String) {
                settings.activeDashboardId = dashboardId
                destination = CarSectionDestination.DASHBOARD
            }

            override fun cycleSplitLayout() {
                settings.splitLayout = settings.splitLayout.next()
                destination = CarSectionDestination.SPLIT_APPS
            }

            override fun selectSplitLayout(kind: SplitLayoutKind) {
                settings.splitLayout = kind
                destination = CarSectionDestination.SPLIT_APPS
            }

            override fun toggleDayNight() {
                val next = !latestIsNight
                manualNightOverride = next
                settings.dayNightPolicy = if (next) DayNightPolicy.FORCE_NIGHT else DayNightPolicy.FORCE_DAY
            }

            override fun mediaPlayPause() {
                if (latestYtState.currentUrl != null) ytController.togglePlayPause()
                else runtime.actions.mediaPlayPause()
            }

            override fun mediaNext() {
                if (latestYtState.currentUrl != null) ytController.playNextRelated()
                else runtime.actions.mediaNext()
            }

            override fun mediaPrevious() {
                if (latestYtState.currentUrl != null) ytController.seekBy(-10_000L)
                else runtime.actions.mediaPrevious()
            }

            override fun openAppDrawer(slotId: Int?) {
                drawerTargetSlot = slotId
                appDrawerOpen = true
            }

            override fun closeAppDrawer() {
                appDrawerOpen = false
            }

            override fun assignAppToSlot(slotId: Int, packageName: String) {
                when {
                    latestDestination == CarSectionDestination.DASHBOARD && slotId == 1 ->
                        settings.vipCenterPackage = packageName
                    latestDestination == CarSectionDestination.DASHBOARD && slotId == 2 ->
                        settings.vipRightPackage = packageName
                    else -> {
                        settings.setSlotPackage(slotId, packageName)
                        if (latestDestination != CarSectionDestination.SPLIT_APPS && latestOperatingMode == OperatingMode.FULL_MODE) {
                            destination = CarSectionDestination.SPLIT_APPS
                        }
                    }
                }
                appDrawerOpen = false
            }

            override fun sendBack() {
                when {
                    appDrawerOpen -> appDrawerOpen = false
                    latestOperatingMode == OperatingMode.FULL_MODE &&
                        (latestDestination == CarSectionDestination.SPLIT_APPS || latestDestination == CarSectionDestination.DASHBOARD) ->
                        multiSlotManager.sendBackToFocusedSlot()
                    latestDestination != CarSectionDestination.DASHBOARD ->
                        destination = CarSectionDestination.DASHBOARD
                }
            }

            override fun pinAlertPoint(type: AlertType, speedLimitKmh: Int?) {
                val pLat = latestLat ?: 21.0285
                val pLon = latestLon ?: 105.8542
                val pt = SpeedAlertPoint(
                    lat = pLat,
                    lon = pLon,
                    type = type,
                    speedLimitKmh = speedLimitKmh,
                    bearingDeg = latestBearing,
                    label = speedLimitKmh?.let { "${type.displayLabel} $it" } ?: type.displayLabel,
                    source = "pinned_car"
                )
                uiScope.launch(Dispatchers.IO) {
                    alertStore.insertPoint(pt)
                }
                localNotice = "Đã ghim ${pt.label}"
            }

            override fun dismissNotice() {
                localNotice = null
                multiSlotManager.clearNotice()
            }
        }
    }

    BackHandler(enabled = appDrawerOpen || destination != CarSectionDestination.DASHBOARD) {
        actions.sendBack()
    }

    val activeTitle = if (ytState.currentUrl != null) ytState.currentTitle else runtime.ui.nowPlaying?.title ?: "Chưa phát nhạc"
    val activeArtist = if (ytState.currentUrl != null) ytState.currentUploader else runtime.ui.nowPlaying?.subtitle ?: "LimoPlay"
    val activePlaying = if (ytState.currentUrl != null) ytState.isPlaying else (runtime.ui.nowPlaying?.playing == true)

    val uiState = LimoCarUiState(
        operatingMode = operatingMode,
        destination = destination,
        isNight = isNight,
        activeDashboardId = activeDashboardId,
        dockPosition = dockPosition,
        splitLayout = splitLayout,
        speedKmh = speedKmh,
        speedLimitKmh = alertState.activeSpeedLimitKmh,
        isOverSpeed = alertState.isOverSpeed,
        nearestCameraLabel = alertState.nearestCamera?.label,
        nearestCameraDistM = alertState.distanceToCameraM,
        tripDistanceKm = tripDistanceMeters / 1000f,
        tripDurationMin = tripDurationMin,
        weatherTempC = runtime.ui.weather?.temperature,
        weatherCondition = runtime.ui.weather?.let { wmoWeatherLabel(it.code) },
        showWeather = settings.showWeather,
        clockText = clockText,
        batteryPercent = batteryPct,
        wifiConnected = wifiOn,
        licensePlateText = settings.licensePlateText,
        licensePlateType = settings.licensePlateType,
        carDisplayName = settings.carDisplayName,
        carImageUri = settings.carImageUri,
        wallpaperUri = settings.wallpaperUri,
        nowPlayingTitle = activeTitle,
        nowPlayingArtist = activeArtist,
        isPlaying = activePlaying,
        activeSlotPackages = settings.allSlotPackages(),
        appDrawerOpen = appDrawerOpen,
        targetSlotForDrawer = drawerTargetSlot,
        noticeBanner = fallbackNotice ?: localNotice
    )

    LimoCarTheme(isNight = isNight) {
        val tokens = LocalLimoTokens.current
        Box(modifier = modifier.fillMaxSize()) {
            WidgetRegistry.BackdropLayer(
                wallpaperUri = uiState.wallpaperUri,
                modifier = Modifier.fillMaxSize()
            )

            val mainArea = @Composable { areaModifier: Modifier ->
                when (destination) {
                    CarSectionDestination.DASHBOARD -> {
                        val plugin = DashboardRegistry.byId(uiState.activeDashboardId)
                        plugin.Content(
                            state = uiState,
                            actions = actions,
                            slotContent = { slotId, slotMod ->
                                val fullPkg = when (slotId) {
                                    1 -> settings.vipCenterPackage
                                    2 -> settings.vipRightPackage
                                    else -> null
                                }
                                if (operatingMode == OperatingMode.FULL_MODE && !fullPkg.isNullOrBlank()) {
                                    MultiAppSlotView(
                                        slotId = slotId,
                                        packageName = fullPkg,
                                        manager = multiSlotManager,
                                        onPickApp = { actions.openAppDrawer(slotId) },
                                        modifier = slotMod
                                    )
                                } else {
                                    when (slotId) {
                                        1 -> YouTubeCarScreen(
                                            controller = ytController,
                                            compactCardMode = true,
                                            modifier = slotMod
                                        )
                                        else -> MapLibreCarView(
                                            lat = lat,
                                            lon = lon,
                                            bearingDeg = bearing,
                                            state = uiState,
                                            actions = actions,
                                            modifier = slotMod
                                        )
                                    }
                                }
                            },
                            modifier = areaModifier
                        )
                    }

                    CarSectionDestination.YOUTUBE -> {
                        YouTubeCarScreen(
                            controller = ytController,
                            compactCardMode = false,
                            modifier = areaModifier
                        )
                    }

                    CarSectionDestination.MAP -> {
                        MapLibreCarView(
                            lat = lat,
                            lon = lon,
                            bearingDeg = bearing,
                            state = uiState,
                            actions = actions,
                            modifier = areaModifier
                                .clip(RoundedCornerShape(tokens.radii.cardOuter))
                        )
                    }

                    CarSectionDestination.SPLIT_APPS -> {
                        if (operatingMode == OperatingMode.FULL_MODE) {
                            SplitAppsGrid(
                                layoutKind = splitLayout,
                                slotPackages = uiState.activeSlotPackages,
                                manager = multiSlotManager,
                                onPickApp = { slotId -> actions.openAppDrawer(slotId) },
                                modifier = areaModifier
                            )
                        } else {
                            // SAFE_MODE fallback split view: YouTube + MapLibre side by side
                            Row(
                                modifier = areaModifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.md)
                            ) {
                                WidgetRegistry.FrostedCard(Modifier.weight(0.45f).fillMaxHeight()) {
                                    YouTubeCarScreen(ytController, compactCardMode = true)
                                }
                                WidgetRegistry.FrostedCard(Modifier.weight(0.55f).fillMaxHeight()) {
                                    MapLibreCarView(lat, lon, bearing, uiState, actions)
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.dockPosition == DockPosition.BOTTOM) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(tokens.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(tokens.spacing.md)
                ) {
                    mainArea(Modifier.fillMaxWidth().weight(1f))
                    WidgetRegistry.FloatingCarDock(state = uiState, actions = actions)
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(tokens.spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.md)
                ) {
                    WidgetRegistry.FloatingCarDock(state = uiState, actions = actions)
                    mainArea(Modifier.weight(1f).fillMaxHeight())
                }
            }

            uiState.noticeBanner?.let { msg ->
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = tokens.spacing.md)
                        .clip(RoundedCornerShape(tokens.radii.dockControl))
                        .background(tokens.palette.cardSurface)
                        .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.dockControl))
                        .clickable { actions.dismissNotice() }
                        .padding(horizontal = tokens.spacing.lg, vertical = tokens.spacing.sm)
                ) {
                    Text(text = msg, style = tokens.type.bodyMedium, color = tokens.palette.textPrimary)
                }
            }

            if (uiState.appDrawerOpen) {
                CarAppDrawerOverlay(
                    targetSlotId = uiState.targetSlotForDrawer,
                    onSelectApp = { slotId, pkg -> actions.assignAppToSlot(slotId, pkg) },
                    onDismiss = { actions.closeAppDrawer() }
                )
            }
        }
    }
}

@Composable
private fun SplitAppsGrid(
    layoutKind: SplitLayoutKind,
    slotPackages: Map<Int, String>,
    manager: MultiSlotManager,
    onPickApp: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLimoTokens.current
    val gap = tokens.spacing.md

    when (layoutKind) {
        SplitLayoutKind.SINGLE -> {
            WidgetRegistry.FrostedCard(modifier = modifier.fillMaxSize()) {
                MultiAppSlotView(0, slotPackages[0], manager, { onPickApp(0) })
            }
        }
        SplitLayoutKind.SPLIT_65_35 -> {
            Row(modifier = modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                WidgetRegistry.FrostedCard(Modifier.weight(0.65f).fillMaxHeight()) {
                    MultiAppSlotView(0, slotPackages[0], manager, { onPickApp(0) })
                }
                WidgetRegistry.FrostedCard(Modifier.weight(0.35f).fillMaxHeight()) {
                    MultiAppSlotView(1, slotPackages[1], manager, { onPickApp(1) })
                }
            }
        }
        SplitLayoutKind.SPLIT_50_50 -> {
            Row(modifier = modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                WidgetRegistry.FrostedCard(Modifier.weight(0.50f).fillMaxHeight()) {
                    MultiAppSlotView(0, slotPackages[0], manager, { onPickApp(0) })
                }
                WidgetRegistry.FrostedCard(Modifier.weight(0.50f).fillMaxHeight()) {
                    MultiAppSlotView(1, slotPackages[1], manager, { onPickApp(1) })
                }
            }
        }
        SplitLayoutKind.TRIPLE -> {
            Row(modifier = modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                WidgetRegistry.FrostedCard(Modifier.weight(0.60f).fillMaxHeight()) {
                    MultiAppSlotView(0, slotPackages[0], manager, { onPickApp(0) })
                }
                Column(Modifier.weight(0.40f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                    WidgetRegistry.FrostedCard(Modifier.weight(1f).fillMaxWidth()) {
                        MultiAppSlotView(1, slotPackages[1], manager, { onPickApp(1) })
                    }
                    WidgetRegistry.FrostedCard(Modifier.weight(1f).fillMaxWidth()) {
                        MultiAppSlotView(2, slotPackages[2], manager, { onPickApp(2) })
                    }
                }
            }
        }
        SplitLayoutKind.QUAD -> {
            Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    WidgetRegistry.FrostedCard(Modifier.weight(1f).fillMaxHeight()) {
                        MultiAppSlotView(0, slotPackages[0], manager, { onPickApp(0) })
                    }
                    WidgetRegistry.FrostedCard(Modifier.weight(1f).fillMaxHeight()) {
                        MultiAppSlotView(1, slotPackages[1], manager, { onPickApp(1) })
                    }
                }
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    WidgetRegistry.FrostedCard(Modifier.weight(1f).fillMaxHeight()) {
                        MultiAppSlotView(2, slotPackages[2], manager, { onPickApp(2) })
                    }
                    WidgetRegistry.FrostedCard(Modifier.weight(1f).fillMaxHeight()) {
                        MultiAppSlotView(3, slotPackages[3], manager, { onPickApp(3) })
                    }
                }
            }
        }
    }
}

private fun formatClockNow(): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date())

private fun readBatteryPercent(context: Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)) ?: return 100
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    return if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt().coerceIn(0, 100) else 100
}

private fun isWifiConnected(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
    val net = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
}

private fun wmoWeatherLabel(code: Int): String = when (code) {
    0 -> "Trời quang"
    1, 2, 3 -> "Có mây"
    45, 48 -> "Sương mù"
    in 51..67, in 80..82 -> "Có mưa"
    in 71..77, 85, 86 -> "Tuyết"
    in 95..99 -> "Mưa dông"
    else -> "Ổn định"
}
