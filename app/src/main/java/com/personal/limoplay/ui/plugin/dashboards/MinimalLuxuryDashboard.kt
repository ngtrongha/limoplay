package com.personal.limoplay.ui.plugin.dashboards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * Minimal Luxury dashboard: 35% Telemetry/Media + 65% Primary Map.
 */
object MinimalLuxuryDashboard : CarDashboardPlugin {
    override val id: String = "minimal_luxury"
    override val name: String = "Minimal Luxury"

    override val layoutSpec = DashboardLayoutSpec(
        id = id,
        name = name,
        defaultDockPosition = DockPosition.BOTTOM,
        slots = listOf(
            SlotRect(slotId = 1, left = 0f, top = 0f, width = 0.35f, height = 1f, kind = SlotKind.MEDIA_OR_APP),
            SlotRect(slotId = 2, left = 0.35f, top = 0f, width = 0.65f, height = 1f, kind = SlotKind.MAP_OR_APP)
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
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.md)
        ) {
            WidgetRegistry.FrostedCard(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WidgetRegistry.WeatherAndSpeedLimitHeader(state)
                    WidgetRegistry.SpeedHeroReadout(state.speedKmh, state.isOverSpeed)
                    WidgetRegistry.VietnamLicensePlate(state.licensePlateText, state.licensePlateType)
                    Spacer(Modifier.height(tokens.spacing.sm))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(tokens.radii.cardInner))
                    ) {
                        slotContent(1, Modifier.fillMaxSize())
                    }
                }
            }

            WidgetRegistry.FrostedCard(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(tokens.radii.cardInner))
                ) {
                    slotContent(2, Modifier.fillMaxSize())
                }
            }
        }
    }
}
