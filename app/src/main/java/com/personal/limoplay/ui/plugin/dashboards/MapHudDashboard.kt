package com.personal.limoplay.ui.plugin.dashboards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.personal.limoplay.settings.DockPosition
import com.personal.limoplay.ui.plugin.CarDashboardPlugin
import com.personal.limoplay.ui.plugin.DashboardLayoutSpec
import com.personal.limoplay.ui.plugin.LimoCarActions
import com.personal.limoplay.ui.plugin.LimoCarUiState
import com.personal.limoplay.ui.plugin.SlotKind
import com.personal.limoplay.ui.plugin.SlotRect
import com.personal.limoplay.ui.plugin.WidgetRegistry
import com.personal.limoplay.ui.tokens.LocalLimoTokens

/**
 * Full-bleed Map HUD with collapsible translucent speed & limit overlay.
 */
object MapHudDashboard : CarDashboardPlugin {
    override val id: String = "map_hud"
    override val name: String = "Map HUD"

    override val layoutSpec = DashboardLayoutSpec(
        id = id,
        name = name,
        defaultDockPosition = DockPosition.BOTTOM,
        slots = listOf(
            SlotRect(slotId = 2, left = 0f, top = 0f, width = 1f, height = 1f, kind = SlotKind.MAP_OR_APP)
        )
    )

    @Composable
    override fun Content(
        state: LimoCarUiState,
        actions: LimoCarActions,
        slotContent: @Composable (slotId: Int, modifier: Modifier) -> Unit,
        modifier: Modifier
    ) {
        val tokens = LocalLimoTokens.current
        var hudVisible by remember { mutableStateOf(true) }

        Box(
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(tokens.radii.cardOuter))
                .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.cardOuter))
        ) {
            slotContent(2, Modifier.fillMaxSize())

            if (hudVisible) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(tokens.spacing.md)
                        .clip(RoundedCornerShape(tokens.radii.dockOuter))
                        .background(tokens.palette.cardSurface)
                        .border(tokens.borderWidth, tokens.palette.hairline, RoundedCornerShape(tokens.radii.dockOuter))
                        .padding(horizontal = tokens.spacing.lg, vertical = tokens.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.md)
                ) {
                    WidgetRegistry.SpeedHeroReadout(state.speedKmh, state.isOverSpeed)
                    state.speedLimitKmh?.let { limit ->
                        WidgetRegistry.SpeedLimitBadge(limit, state.isOverSpeed)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(tokens.spacing.md)
                    .size(tokens.touchTarget)
                    .clip(CircleShape)
                    .background(tokens.palette.cardSurface)
                    .border(tokens.borderWidth, tokens.palette.hairline, CircleShape)
                    .clickable { hudVisible = !hudVisible },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (hudVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = "Ẩn/hiện HUD",
                    tint = tokens.palette.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
