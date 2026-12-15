package com.personal.limoplay.ui.plugin.dashboards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
 * Default VIP Showroom Limo Green dashboard:
 * 3 frosted-glass cards (28% Vehicle/Speed/Plate · 34% Media/YouTube · 38% Map/Navigation)
 * paired with a floating dock.
 */
object VipShowroomDashboard : CarDashboardPlugin {
    override val id: String = "vip_showroom"
    override val name: String = "VIP Showroom Limo Green"

    override val layoutSpec = DashboardLayoutSpec(
        id = id,
        name = name,
        defaultDockPosition = DockPosition.BOTTOM,
        slots = listOf(
            SlotRect(slotId = 0, left = 0f, top = 0f, width = 0.28f, height = 1f, kind = SlotKind.VEHICLE_STATUS),
            SlotRect(slotId = 1, left = 0.28f, top = 0f, width = 0.34f, height = 1f, kind = SlotKind.MEDIA_OR_APP),
            SlotRect(slotId = 2, left = 0.62f, top = 0f, width = 0.38f, height = 1f, kind = SlotKind.MAP_OR_APP)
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
            // Card 1 (28%): Vehicle status, speed, Limo Green visual, VN license plate, trip
            WidgetRegistry.FrostedCard(
                modifier = Modifier
                    .weight(0.28f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    WidgetRegistry.WeatherAndSpeedLimitHeader(state)
                    WidgetRegistry.SpeedHeroReadout(
                        speedKmh = state.speedKmh,
                        isOverSpeed = state.isOverSpeed
                    )
                    WidgetRegistry.LimoGreenVehicleVisual(
                        carImageUri = state.carImageUri,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    Spacer(Modifier.height(tokens.spacing.xs))
                    WidgetRegistry.VietnamLicensePlate(
                        plateText = state.licensePlateText,
                        plateType = state.licensePlateType
                    )
                    Spacer(Modifier.height(tokens.spacing.xs))
                    WidgetRegistry.TripSummaryLine(state)
                }
            }

            // Card 2 (34%): YouTube Native (SAFE_MODE) or assigned Android app (FULL_MODE)
            WidgetRegistry.FrostedCard(
                modifier = Modifier
                    .weight(0.34f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(tokens.radii.cardInner))
                ) {
                    slotContent(1, Modifier.fillMaxSize())
                }
            }

            // Card 3 (38%): MapLibre + SpeedAlertEngine (SAFE_MODE) or Vietmap/Google Maps (FULL_MODE)
            WidgetRegistry.FrostedCard(
                modifier = Modifier
                    .weight(0.38f)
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
