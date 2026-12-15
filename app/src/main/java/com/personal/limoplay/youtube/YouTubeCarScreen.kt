package com.personal.limoplay.youtube

import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.personal.limoplay.ui.tokens.LocalLimoTokens

private enum class YouTubeTab(val label: String) {
    SEARCH("Tìm kiếm"),
    RELATED("Tiếp theo"),
    HISTORY("Lịch sử"),
    FAVORITES("Yêu thích")
}

@Composable
fun YouTubeCarScreen(
    controller: YouTubePlayerController,
    compactCardMode: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLimoTokens.current
    val state by controller.state.collectAsState()
    var query by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(YouTubeTab.RELATED) }

    val videoSurface = @Composable { boxModifier: Modifier ->
        Box(
            modifier = boxModifier
                .clip(RoundedCornerShape(tokens.radii.cardInner))
                .background(Color(0xFF0A0B0D))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) controller.seekBy(-10_000L)
                            else controller.seekBy(10_000L)
                        },
                        onTap = { controller.togglePlayPause() }
                    )
                }
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            private var activeSurface: Surface? = null
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                                activeSurface = Surface(st)
                                controller.attachSurface(activeSurface)
                            }
                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                controller.detachSurface(activeSurface)
                                activeSurface?.release()
                                activeSurface = null
                                return true
                            }
                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                        }
                    }
                }
            )

            if (state.isLoading) {
                CircularProgressIndicator(
                    color = tokens.palette.accent,
                    modifier = Modifier.align(Alignment.Center).size(32.dp)
                )
            }

            if (state.currentUrl == null && !state.isLoading) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(tokens.spacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    Text(
                        text = state.errorMessage ?: "YouTube Native sạch quảng cáo",
                        style = tokens.type.bodyMedium,
                        color = Color(0xFFEDEDED)
                    )
                    Text(
                        text = "Chạm đúp trái/phải tua ±10s · Hỗ trợ phát nền",
                        style = tokens.type.meta,
                        color = Color(0xFFA1A1A6)
                    )
                }
            }
        }
    }

    if (compactCardMode) {
        // Inside 34% VIP Showroom middle card: clean video + large touch controls
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.currentTitle,
                    style = tokens.type.bodyMedium,
                    color = tokens.palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (state.qualityOptions.isNotEmpty()) {
                    Text(
                        text = "${state.activeHeightPx}p",
                        style = tokens.type.meta,
                        color = tokens.palette.textSecondary,
                        modifier = Modifier.padding(start = tokens.spacing.sm)
                    )
                }
            }

            videoSurface(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                YouTubeActionBtn(Icons.Rounded.FastRewind, "Tua -10s") { controller.seekBy(-10_000L) }
                YouTubeActionBtn(
                    if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    "Phát/Dừng"
                ) { controller.togglePlayPause() }
                YouTubeActionBtn(Icons.Rounded.FastForward, "Tua +10s") { controller.seekBy(10_000L) }
                YouTubeActionBtn(Icons.Rounded.SkipNext, "Tiếp theo") { controller.playNextRelated() }
            }
        }
    } else {
        // Full-screen car YouTube layout: Video left (62%) + Search & Queue right (38%)
        Row(
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(tokens.radii.cardOuter))
                .background(tokens.palette.cardSurface)
                .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.cardOuter))
                .padding(tokens.radii.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.md)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
            ) {
                videoSurface(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.currentTitle,
                            style = tokens.type.bodyMedium,
                            color = tokens.palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.errorMessage ?: state.currentUploader,
                            style = tokens.type.meta,
                            color = if (state.errorMessage != null) tokens.palette.alertRed else tokens.palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isFav = state.favorites.any { it.url == state.currentUrl }
                        YouTubeActionBtn(
                            if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            "Yêu thích"
                        ) { controller.toggleFavoriteCurrent() }
                        YouTubeActionBtn(Icons.Rounded.FastRewind, "-10s") { controller.seekBy(-10_000L) }
                        YouTubeActionBtn(
                            if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            "Phát/Dừng"
                        ) { controller.togglePlayPause() }
                        YouTubeActionBtn(Icons.Rounded.FastForward, "+10s") { controller.seekBy(10_000L) }
                        YouTubeActionBtn(Icons.Rounded.SkipNext, "Tiếp") { controller.playNextRelated() }
                    }
                }
                if (state.qualityOptions.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xs)) {
                        state.qualityOptions.forEach { opt ->
                            val selected = opt.heightPx == state.activeHeightPx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(tokens.radii.badge))
                                    .background(if (selected) tokens.palette.accent else tokens.palette.raisedSurface)
                                    .clickable { controller.selectQuality(opt) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${opt.heightPx}p",
                                    style = tokens.type.meta,
                                    color = if (selected) tokens.palette.onAccent else tokens.palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(tokens.radii.dockControl))
                        .background(tokens.palette.raisedSurface)
                        .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.dockControl))
                        .padding(horizontal = tokens.spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = tokens.type.body.copy(color = tokens.palette.textPrimary),
                        cursorBrush = SolidColor(tokens.palette.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text("Tìm kiếm", style = tokens.type.body, color = tokens.palette.textMuted)
                            }
                            inner()
                        }
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(tokens.radii.badge))
                            .clickable {
                                activeTab = YouTubeTab.SEARCH
                                controller.search(query)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Tìm", tint = tokens.palette.accent)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    YouTubeTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(tokens.radii.badge))
                                .background(if (selected) tokens.palette.accent else tokens.palette.raisedSurface)
                                .clickable { activeTab = tab },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = tokens.type.meta,
                                color = if (selected) tokens.palette.onAccent else tokens.palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                val listItems = when (activeTab) {
                    YouTubeTab.SEARCH -> state.searchResults
                    YouTubeTab.RELATED -> state.related
                    YouTubeTab.HISTORY -> state.history
                    YouTubeTab.FAVORITES -> state.favorites
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
                ) {
                    items(listItems, key = { "${activeTab.name}:${it.url}" }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(tokens.radii.dockControl))
                                .background(tokens.palette.raisedSurface)
                                .clickable { controller.playUrl(item.url) }
                                .padding(tokens.spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = tokens.type.bodyMedium,
                                    color = tokens.palette.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.uploader,
                                    style = tokens.type.meta,
                                    color = tokens.palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(controller) {
        onDispose { controller.detachSurface(null) }
    }
}

@Composable
private fun YouTubeActionBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val tokens = LocalLimoTokens.current
    Box(
        modifier = Modifier
            .size(tokens.touchTarget)
            .clip(RoundedCornerShape(tokens.radii.dockControl))
            .background(tokens.palette.raisedSurface)
            .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.dockControl))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tokens.palette.textPrimary, modifier = Modifier.size(22.dp))
    }
}
