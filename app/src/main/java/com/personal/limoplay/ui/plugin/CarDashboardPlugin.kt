package com.personal.limoplay.ui.plugin

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.personal.limoplay.ui.plugin.dashboards.MapHudDashboard
import com.personal.limoplay.ui.plugin.dashboards.MinimalLuxuryDashboard
import com.personal.limoplay.ui.plugin.dashboards.VipShowroomDashboard
import java.util.concurrent.CopyOnWriteArrayList

interface CarDashboardPlugin {
    val id: String
    val name: String
    val layoutSpec: DashboardLayoutSpec

    @Composable
    fun Content(
        state: LimoCarUiState,
        actions: LimoCarActions,
        slotContent: @Composable (slotId: Int, modifier: Modifier) -> Unit,
        modifier: Modifier
    )
}

/**
 * Plugin registry for LimoPlay dashboards. Adding a new dashboard in the future only requires
 * implementing [CarDashboardPlugin] and registering it here.
 */
object DashboardRegistry {
    private val plugins = CopyOnWriteArrayList<CarDashboardPlugin>(
        listOf(
            VipShowroomDashboard,
            MinimalLuxuryDashboard,
            MapHudDashboard
        )
    )

    fun register(plugin: CarDashboardPlugin) {
        plugins.removeAll { it.id == plugin.id }
        plugins.add(plugin)
    }

    fun all(): List<CarDashboardPlugin> = plugins.toList()

    fun byId(id: String?): CarDashboardPlugin =
        plugins.firstOrNull { it.id == id } ?: VipShowroomDashboard
}
