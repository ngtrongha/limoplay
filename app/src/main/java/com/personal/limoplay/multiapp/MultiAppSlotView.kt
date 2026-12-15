package com.personal.limoplay.multiapp

import android.graphics.SurfaceTexture
import android.view.MotionEvent
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.personal.limoplay.ui.tokens.LocalLimoTokens

/**
 * Renders a third-party Android app hosted inside a Shizuku VirtualDisplay onto a rounded
 * HWUI [TextureView] and forwards multi-touch events directly to [MultiSlotManager].
 */
@Composable
fun MultiAppSlotView(
    slotId: Int,
    packageName: String?,
    manager: MultiSlotManager,
    onPickApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLimoTokens.current
    var launchStatus by remember(slotId, packageName) { mutableIntStateOf(0) }
    var activeSurface by remember(slotId) { mutableStateOf<Surface?>(null) }

    if (packageName.isNullOrBlank()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(tokens.radii.cardInner))
                .background(tokens.palette.raisedSurface)
                .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.cardInner))
                .clickable(onClick = onPickApp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Chọn ứng dụng",
                    tint = tokens.palette.accent,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Chọn ứng dụng cho ô ${slotId + 1}",
                    style = tokens.type.bodyMedium,
                    color = tokens.palette.textPrimary
                )
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(tokens.radii.cardInner))
    ) {
        key(slotId, packageName) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        setOnTouchListener { v, ev ->
                            val viewW = v.width.coerceAtLeast(1)
                            val viewH = v.height.coerceAtLeast(1)
                            val targetW = viewW.coerceAtLeast(320)
                            val targetH = viewH.coerceAtLeast(240)
                            val scaleX = targetW.toFloat() / viewW.toFloat()
                            val scaleY = targetH.toFloat() / viewH.toFloat()
                            val count = ev.pointerCount.coerceIn(1, 5)
                            val ids = IntArray(count)
                            val xs = FloatArray(count)
                            val ys = FloatArray(count)
                            for (i in 0 until count) {
                                ids[i] = ev.getPointerId(i)
                                xs[i] = ev.getX(i) * scaleX
                                ys[i] = ev.getY(i) * scaleY
                            }
                            manager.sendTouch(
                                slotId = slotId,
                                downTime = ev.downTime,
                                eventTime = ev.eventTime,
                                action = ev.action,
                                pointerCount = count,
                                pointerIds = ids,
                                xs = xs,
                                ys = ys
                            )
                            true
                        }

                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                                val s = Surface(st)
                                activeSurface = s
                                val dpi = SplitLayoutSpec.optimalDpiForSlot(w)
                                manager.startAppInSlot(slotId, s, w.coerceAtLeast(320), h.coerceAtLeast(240), dpi, packageName) { vd ->
                                    launchStatus = vd
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                                val s = activeSurface ?: return
                                val dpi = SplitLayoutSpec.optimalDpiForSlot(w)
                                manager.resizeSlot(slotId, s, w.coerceAtLeast(320), h.coerceAtLeast(240), dpi)
                            }

                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                manager.stopSlot(slotId)
                                activeSurface = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                        }
                    }
                }
            )
        }

        if (launchStatus < 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.palette.raisedSurface)
                    .padding(tokens.spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Không mở được $packageName (mã $launchStatus)",
                    style = tokens.type.bodyMedium,
                    color = tokens.palette.alertRed
                )
                Text(
                    text = "Chạm để chọn ứng dụng khác",
                    style = tokens.type.meta,
                    color = tokens.palette.textSecondary,
                    modifier = Modifier
                        .padding(top = tokens.spacing.sm)
                        .clickable(onClick = onPickApp)
                )
            }
        }
    }

    DisposableEffect(slotId, packageName) {
        onDispose {
            manager.stopSlot(slotId)
        }
    }
}
