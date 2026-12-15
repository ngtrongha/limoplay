package com.personal.limoplay.multiapp

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personal.limoplay.ui.tokens.LocalLimoTokens

data class InstalledCarApp(
    val packageName: String,
    val label: String,
    val pinned: Boolean
)

private val PINNED_PACKAGES = listOf(
    "vn.vietmap.live",
    "com.vietmap.s2",
    "com.gspeed.vietmap",
    "com.google.android.apps.maps",
    "com.google.android.youtube",
    "app.revanced.android.youtube",
    "com.zing.zalo",
    "com.spotify.music",
    "com.zing.mp3"
)

fun queryInstalledLaunchableApps(context: Context): List<InstalledCarApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .mapNotNull { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            InstalledCarApp(
                packageName = pkg,
                label = ri.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg },
                pinned = pkg in PINNED_PACKAGES
            )
        }
        .distinctBy { it.packageName }
        .sortedWith(compareByDescending<InstalledCarApp> { it.pinned }.thenBy { it.label.lowercase() })
}

@Composable
fun CarAppDrawerOverlay(
    targetSlotId: Int?,
    onSelectApp: (slotId: Int, packageName: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLimoTokens.current
    val context = LocalContext.current
    val apps = remember(context) { queryInstalledLaunchableApps(context) }
    val resolvedSlot = targetSlotId ?: 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onDismiss)
            .padding(tokens.spacing.xl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(tokens.radii.cardOuter))
                .background(tokens.palette.cardSurface)
                .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.cardOuter))
                .clickable(enabled = false) {}
                .padding(tokens.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chọn ứng dụng cho ô ${resolvedSlot + 1}",
                    style = tokens.type.title,
                    color = tokens.palette.textPrimary
                )
                Box(
                    modifier = Modifier
                        .size(tokens.touchTarget)
                        .clip(RoundedCornerShape(tokens.radii.dockControl))
                        .background(tokens.palette.raisedSurface)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = tokens.palette.textPrimary)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 180.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm),
                modifier = Modifier.weight(1f)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(tokens.radii.dockControl))
                            .background(tokens.palette.raisedSurface)
                            .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.dockControl))
                            .clickable { onSelectApp(resolvedSlot, app.packageName) }
                            .padding(horizontal = tokens.spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = if (app.pinned) tokens.palette.accent else tokens.palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = app.label,
                            style = tokens.type.bodyMedium,
                            color = tokens.palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
