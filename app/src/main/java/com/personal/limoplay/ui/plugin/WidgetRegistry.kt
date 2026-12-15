package com.personal.limoplay.ui.plugin

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.limoplay.settings.DockPosition
import com.personal.limoplay.settings.PlateType
import com.personal.limoplay.spike.OperatingMode
import com.personal.limoplay.ui.tokens.LocalLimoTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reusable, state-driven widgets for any LimoPlay dashboard plugin.
 */
object WidgetRegistry {

    @Composable
    fun BackdropLayer(wallpaperUri: String?, modifier: Modifier = Modifier) {
        val tokens = LocalLimoTokens.current
        val context = LocalContext.current
        val bitmap = produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, wallpaperUri) {
            value = if (wallpaperUri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(wallpaperUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
        Box(modifier = modifier.background(tokens.palette.backdropBase)) {
            bitmap.value?.let { img ->
                Image(
                    bitmap = img,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (tokens.palette.isNight) Color(0x800B0C0E) else Color(0x33F7F4EE)
                        )
                )
            }
        }
    }

    @Composable
    fun FrostedCard(
        modifier: Modifier = Modifier,
        content: @Composable () -> Unit
    ) {
        val tokens = LocalLimoTokens.current
        val shape = RoundedCornerShape(tokens.radii.cardOuter)
        Box(
            modifier = modifier
                .clip(shape)
                .background(tokens.palette.cardSurface)
                .border(tokens.borderWidth, tokens.palette.hairline, shape)
                .padding(tokens.radii.cardPadding)
        ) {
            content()
        }
    }

    @Composable
    fun WeatherAndSpeedLimitHeader(state: LimoCarUiState, modifier: Modifier = Modifier) {
        val tokens = LocalLimoTokens.current
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.showWeather) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = tokens.palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = state.weatherTempC?.let { "${it}°C" } ?: "--°C",
                        style = tokens.type.bodyMedium,
                        color = tokens.palette.textPrimary
                    )
                }
            } else {
                Text(
                    text = state.carDisplayName,
                    style = tokens.type.meta,
                    color = tokens.palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            state.speedLimitKmh?.let { limit ->
                SpeedLimitBadge(limitKmh = limit, isOverSpeed = state.isOverSpeed)
            }
        }
    }

    @Composable
    fun SpeedLimitBadge(limitKmh: Int, isOverSpeed: Boolean, modifier: Modifier = Modifier) {
        val tokens = LocalLimoTokens.current
        val fill = if (isOverSpeed) tokens.palette.alertRed else Color.White
        val textCol = if (isOverSpeed) tokens.palette.onAlertRed else Color(0xFF171717)
        Box(
            modifier = modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(fill)
                .border(3.dp, tokens.palette.alertRed, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = limitKmh.toString(),
                style = tokens.type.meta.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                color = textCol
            )
        }
    }

    @Composable
    fun SpeedHeroReadout(speedKmh: Int, isOverSpeed: Boolean, modifier: Modifier = Modifier) {
        val tokens = LocalLimoTokens.current
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
        ) {
            Text(
                text = speedKmh.toString(),
                style = tokens.type.speedHero,
                color = if (isOverSpeed) tokens.palette.alertRed else tokens.palette.textPrimary
            )
            Text(
                text = "km/h",
                style = tokens.type.meta,
                color = tokens.palette.textSecondary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }

    @Composable
    fun LimoGreenVehicleVisual(carImageUri: String?, modifier: Modifier = Modifier) {
        val tokens = LocalLimoTokens.current
        val context = LocalContext.current
        val customImg = produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, carImageUri) {
            value = if (carImageUri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(carImageUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        }

        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            val loaded = customImg.value
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = "VinFast Limo Green",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Clean architectural MPV silhouette for VinFast Limo Green with soft studio floor shadow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val floorY = h * 0.80f

                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x55000000), Color.Transparent),
                            center = Offset(w * 0.5f, floorY + h * 0.04f),
                            radius = w * 0.45f
                        ),
                        topLeft = Offset(w * 0.08f, floorY - h * 0.04f),
                        size = Size(w * 0.84f, h * 0.14f)
                    )

                    val bodyColor = if (tokens.palette.isNight) Color(0xFFD4D8DE) else Color(0xFF2B313B)
                    val cabinColor = if (tokens.palette.isNight) Color(0xFF242933) else Color(0xFF151922)
                    val trimColor = tokens.palette.accent

                    val bodyPath = Path().apply {
                        moveTo(w * 0.10f, floorY - h * 0.14f)
                        lineTo(w * 0.14f, h * 0.44f)
                        lineTo(w * 0.30f, h * 0.24f)
                        lineTo(w * 0.78f, h * 0.22f)
                        lineTo(w * 0.90f, h * 0.46f)
                        lineTo(w * 0.91f, floorY - h * 0.12f)
                        close()
                    }
                    drawPath(bodyPath, color = bodyColor)

                    val glassPath = Path().apply {
                        moveTo(w * 0.22f, h * 0.42f)
                        lineTo(w * 0.33f, h * 0.28f)
                        lineTo(w * 0.75f, h * 0.27f)
                        lineTo(w * 0.84f, h * 0.43f)
                        close()
                    }
                    drawPath(glassPath, color = cabinColor)

                    // Subtle EV accent light strip
                    drawRoundRect(
                        color = trimColor,
                        topLeft = Offset(w * 0.12f, h * 0.53f),
                        size = Size(w * 0.10f, h * 0.035f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )

                    val wheelRadius = h * 0.145f
                    val wheelY = floorY - wheelRadius * 0.55f
                    listOf(w * 0.27f, w * 0.74f).forEach { wx ->
                        drawCircle(color = Color(0xFF111317), radius = wheelRadius, center = Offset(wx, wheelY))
                        drawCircle(color = Color(0xFF8C94A0), radius = wheelRadius * 0.55f, center = Offset(wx, wheelY))
                    }
                }
            }
        }
    }

    @Composable
    fun VietnamLicensePlate(
        plateText: String,
        plateType: PlateType,
        modifier: Modifier = Modifier
    ) {
        val tokens = LocalLimoTokens.current
        val bg = if (plateType == PlateType.YELLOW_SERVICE) Color(0xFFFACC15) else Color(0xFFFAFAFA)
        val border = Color(0xFF1F1B16)
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(tokens.radii.badge))
                .background(bg)
                .border(1.5.dp, border, RoundedCornerShape(tokens.radii.badge))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Minimal Vietnam red flag badge
            Canvas(modifier = Modifier.size(width = 16.dp, height = 11.dp)) {
                drawRoundRect(color = Color(0xFFDA251D), cornerRadius = CornerRadius(2f, 2f))
                drawCircle(color = Color(0xFFFFFF00), radius = size.minDimension * 0.24f, center = center)
            }
            Text(
                text = plateText,
                style = tokens.type.plate,
                color = Color(0xFF111111)
            )
        }
    }

    @Composable
    fun TripSummaryLine(state: LimoCarUiState, modifier: Modifier = Modifier) {
        val tokens = LocalLimoTokens.current
        val hrs = state.tripDurationMin / 60
        val mins = state.tripDurationMin % 60
        val dist = "%.1f km".format(state.tripDistanceKm)
        val dur = "%dh%02dm".format(hrs, mins)
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = state.carDisplayName,
                style = tokens.type.bodyMedium,
                color = tokens.palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Trip: $dist · $dur",
                style = tokens.type.meta,
                color = tokens.palette.textSecondary,
                maxLines = 1
            )
        }
    }

    @Composable
    fun FloatingCarDock(
        state: LimoCarUiState,
        actions: LimoCarActions,
        modifier: Modifier = Modifier
    ) {
        val tokens = LocalLimoTokens.current
        val dockShape = RoundedCornerShape(tokens.radii.dockOuter)
        val isBottom = state.dockPosition == DockPosition.BOTTOM

        if (isBottom) {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(dockShape)
                    .background(tokens.palette.dockSurface)
                    .border(tokens.borderWidth, tokens.palette.hairline, dockShape)
                    .padding(horizontal = tokens.radii.dockPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    DockIconButton(
                        icon = Icons.Rounded.Home,
                        label = "Bảng lái",
                        active = state.destination == CarSectionDestination.DASHBOARD,
                        onClick = { actions.openDestination(CarSectionDestination.DASHBOARD) }
                    )
                    DockIconButton(
                        icon = Icons.Rounded.GridView,
                        label = "Chia màn",
                        active = state.destination == CarSectionDestination.SPLIT_APPS,
                        onClick = {
                            if (state.destination == CarSectionDestination.SPLIT_APPS) {
                                actions.cycleSplitLayout()
                            } else {
                                actions.openDestination(CarSectionDestination.SPLIT_APPS)
                            }
                        }
                    )
                    DockIconButton(
                        icon = Icons.Rounded.Map,
                        label = "Bản đồ",
                        active = state.destination == CarSectionDestination.MAP,
                        onClick = { actions.openDestination(CarSectionDestination.MAP) }
                    )
                    DockIconButton(
                        icon = Icons.Rounded.PlayCircle,
                        label = "YouTube",
                        active = state.destination == CarSectionDestination.YOUTUBE,
                        onClick = { actions.openDestination(CarSectionDestination.YOUTUBE) }
                    )
                    DockIconButton(
                        icon = Icons.Rounded.Apps,
                        label = "Ứng dụng",
                        active = state.appDrawerOpen,
                        onClick = { actions.openAppDrawer(null) }
                    )
                    DockIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        label = "Quay lại",
                        active = false,
                        onClick = { actions.sendBack() }
                    )
                }

                // Center compact media bar
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(tokens.radii.dockControl))
                        .background(tokens.palette.raisedSurface)
                        .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.dockControl))
                        .padding(horizontal = tokens.spacing.sm, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = tokens.palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = state.nowPlayingTitle,
                        style = tokens.type.meta,
                        color = tokens.palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(120.dp)
                    )
                    DockIconButton(Icons.Rounded.SkipPrevious, "Trước", false) { actions.mediaPrevious() }
                    DockIconButton(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        "Phát/Dừng",
                        false
                    ) { actions.mediaPlayPause() }
                    DockIconButton(Icons.Rounded.SkipNext, "Tiếp", false) { actions.mediaNext() }
                }

                // Right status cluster: single clock + mode dot + wifi/battery + day/night toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
                ) {
                    val modeColor = if (state.operatingMode == OperatingMode.FULL_MODE) {
                        tokens.palette.fullDot
                    } else {
                        tokens.palette.safeDot
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(modeColor)
                    )
                    Icon(
                        imageVector = if (state.wifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = tokens.palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryStd,
                            contentDescription = null,
                            tint = tokens.palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${state.batteryPercent}%",
                            style = tokens.type.meta,
                            color = tokens.palette.textSecondary
                        )
                    }
                    Text(
                        text = state.clockText,
                        style = tokens.type.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = tokens.palette.textPrimary
                    )
                    DockIconButton(
                        icon = if (state.isNight) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        label = "Sáng/Tối",
                        active = false,
                        onClick = { actions.toggleDayNight() }
                    )
                }
            }
        } else {
            // Optional Left Dock layout
            Column(
                modifier = modifier
                    .fillMaxHeight()
                    .width(68.dp)
                    .clip(dockShape)
                    .background(tokens.palette.dockSurface)
                    .border(tokens.borderWidth, tokens.palette.hairline, dockShape)
                    .padding(vertical = tokens.radii.dockPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    Text(
                        text = state.clockText,
                        style = tokens.type.meta.copy(fontWeight = FontWeight.Medium),
                        color = tokens.palette.textPrimary
                    )
                    val modeColor = if (state.operatingMode == OperatingMode.FULL_MODE) {
                        tokens.palette.fullDot
                    } else {
                        tokens.palette.safeDot
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(modeColor)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    DockIconButton(Icons.Rounded.Home, "Bảng lái", state.destination == CarSectionDestination.DASHBOARD) {
                        actions.openDestination(CarSectionDestination.DASHBOARD)
                    }
                    DockIconButton(Icons.Rounded.GridView, "Chia màn", state.destination == CarSectionDestination.SPLIT_APPS) {
                        if (state.destination == CarSectionDestination.SPLIT_APPS) actions.cycleSplitLayout()
                        else actions.openDestination(CarSectionDestination.SPLIT_APPS)
                    }
                    DockIconButton(Icons.Rounded.Map, "Bản đồ", state.destination == CarSectionDestination.MAP) {
                        actions.openDestination(CarSectionDestination.MAP)
                    }
                    DockIconButton(Icons.Rounded.PlayCircle, "YouTube", state.destination == CarSectionDestination.YOUTUBE) {
                        actions.openDestination(CarSectionDestination.YOUTUBE)
                    }
                    DockIconButton(Icons.Rounded.Apps, "Ứng dụng", state.appDrawerOpen) {
                        actions.openAppDrawer(null)
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    DockIconButton(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        "Phát/Dừng",
                        false
                    ) { actions.mediaPlayPause() }
                    DockIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Quay lại", false) { actions.sendBack() }
                    DockIconButton(
                        if (state.isNight) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        "Sáng/Tối",
                        false
                    ) { actions.toggleDayNight() }
                }
            }
        }
    }

    @Composable
    fun DockIconButton(
        icon: ImageVector,
        label: String,
        active: Boolean,
        onClick: () -> Unit
    ) {
        val tokens = LocalLimoTokens.current
        val shape = RoundedCornerShape(tokens.radii.dockControl)
        Box(
            modifier = Modifier
                .size(tokens.touchTarget)
                .clip(shape)
                .background(if (active) tokens.palette.accent else Color.Transparent)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) tokens.palette.onAccent else tokens.palette.textPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
