package com.personal.limoplay.map

import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.personal.limoplay.diagnostics.CrashLogger
import com.personal.limoplay.ui.plugin.LimoCarActions
import com.personal.limoplay.ui.plugin.LimoCarUiState
import com.personal.limoplay.ui.tokens.LocalLimoTokens
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

private const val STYLE_DAY = "https://tiles.openfreemap.org/styles/liberty"
private const val STYLE_NIGHT = "https://tiles.openfreemap.org/styles/dark"

@Composable
fun MapLibreCarView(
    lat: Double?,
    lon: Double?,
    bearingDeg: Double?,
    state: LimoCarUiState,
    actions: LimoCarActions,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLimoTokens.current
    val context = LocalContext.current
    var mapError by remember { mutableStateOf<String?>(null) }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var pinMenuOpen by remember { mutableStateOf(false) }

    val mapView = remember(context) {
        runCatching {
            MapLibre.getInstance(context.applicationContext)
            val opts = MapLibreMapOptions.createFromAttributes(context, null).apply {
                textureMode(true)
            }
            MapView(context, opts).apply {
                onCreate(Bundle())
            }
        }.onFailure { ex ->
            CrashLogger.recordError("MapLibre", "Failed creating MapView", ex)
            mapError = ex.message ?: "MapView init error"
        }.getOrNull()
    }

    DisposableEffect(mapView) {
        mapView?.onStart()
        mapView?.onResume()
        onDispose {
            runCatching {
                mapView?.onPause()
                mapView?.onStop()
                mapView?.onDestroy()
            }
        }
    }

    LaunchedEffect(mapView, state.isNight) {
        val mv = mapView ?: return@LaunchedEffect
        val styleUrl = if (state.isNight) STYLE_NIGHT else STYLE_DAY
        mv.getMapAsync { map ->
            mapLibreMap = map
            runCatching {
                map.setStyle(styleUrl)
            }.onFailure { ex ->
                CrashLogger.recordError("MapLibre", "Failed loading style $styleUrl", ex)
                mapError = "Bản đồ ngoại tuyến (mất mạng)"
            }
        }
    }

    LaunchedEffect(mapLibreMap, lat, lon, bearingDeg) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (lat != null && lon != null) {
            val pos = CameraPosition.Builder()
                .target(LatLng(lat, lon))
                .zoom(16.0)
                .tilt(42.0)
                .bearing(bearingDeg ?: 0.0)
                .build()
            map.cameraPosition = pos
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (mapView != null && mapError == null) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Calm fallback compass & GPS view if offline or GL unavailable
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.palette.raisedSurface)
                    .padding(tokens.spacing.md),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = tokens.palette.accent,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = mapError ?: "Đang định vị GPS...",
                    style = tokens.type.bodyMedium,
                    color = tokens.palette.textPrimary,
                    modifier = Modifier.padding(top = tokens.spacing.sm)
                )
                if (lat != null && lon != null) {
                    Text(
                        text = "%.5f, %.5f".format(lat, lon),
                        style = tokens.type.meta,
                        color = tokens.palette.textSecondary
                    )
                }
            }
        }

        // Camera alert banner when approaching speed camera
        if (state.nearestCameraLabel != null && state.nearestCameraDistM != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(tokens.spacing.sm)
                    .clip(RoundedCornerShape(tokens.radii.dockControl))
                    .background(tokens.palette.alertRed)
                    .padding(horizontal = tokens.spacing.md, vertical = tokens.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = null,
                    tint = tokens.palette.onAlertRed,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${state.nearestCameraLabel} · ${state.nearestCameraDistM}m",
                    style = tokens.type.meta,
                    color = tokens.palette.onAlertRed
                )
            }
        }

        // One-tap Pin Point button on car screen
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(tokens.spacing.sm)
                .size(tokens.touchTarget)
                .clip(RoundedCornerShape(tokens.radii.dockControl))
                .background(tokens.palette.cardSurface)
                .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.dockControl))
                .clickable { pinMenuOpen = !pinMenuOpen },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (pinMenuOpen) Icons.Rounded.Close else Icons.Rounded.AddLocationAlt,
                contentDescription = "Ghim điểm cảnh báo",
                tint = tokens.palette.accent,
                modifier = Modifier.size(22.dp)
            )
        }

        if (pinMenuOpen) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = tokens.spacing.sm, bottom = 64.dp)
                    .clip(RoundedCornerShape(tokens.radii.dockOuter))
                    .background(tokens.palette.cardSurface)
                    .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.dockOuter))
                    .padding(tokens.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
            ) {
                val quickPins = listOf(
                    Triple("Camera phạt nguội", AlertType.SPEED_CAMERA, null),
                    Triple("Biển 50 km/h", AlertType.SPEED_LIMIT, 50),
                    Triple("Biển 60 km/h", AlertType.SPEED_LIMIT, 60),
                    Triple("Biển 80 km/h", AlertType.SPEED_LIMIT, 80),
                    Triple("Biển 90 km/h", AlertType.SPEED_LIMIT, 90),
                    Triple("Khu dân cư", AlertType.RESIDENTIAL_ZONE, 50)
                )
                quickPins.forEach { (label, type, limit) ->
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(tokens.radii.badge))
                            .background(tokens.palette.raisedSurface)
                            .clickable {
                                actions.pinAlertPoint(type, limit)
                                pinMenuOpen = false
                            }
                            .padding(horizontal = tokens.spacing.md, vertical = tokens.spacing.sm),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(label, style = tokens.type.meta, color = tokens.palette.textPrimary)
                    }
                }
            }
        }
    }
}
