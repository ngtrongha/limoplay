package com.personal.limoplay.ui.plugin

import com.personal.limoplay.settings.DockPosition
import kotlin.math.roundToInt

enum class SlotKind {
    VEHICLE_STATUS,
    MEDIA_OR_APP,
    MAP_OR_APP
}

data class SlotRect(
    val slotId: Int,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val kind: SlotKind
) {
    init {
        require(left in 0f..1f && top in 0f..1f) { "Slot origin must be normalized 0..1" }
        require(width > 0f && height > 0f) { "Slot size must be positive" }
        require(left + width <= 1.001f && top + height <= 1.001f) { "Slot bounds exceed 1.0" }
    }

    fun toPxRect(areaWidth: Int, areaHeight: Int): PxRect = PxRect(
        slotId = slotId,
        left = (left * areaWidth).roundToInt(),
        top = (top * areaHeight).roundToInt(),
        width = (width * areaWidth).roundToInt().coerceAtLeast(1),
        height = (height * areaHeight).roundToInt().coerceAtLeast(1)
    )
}

data class PxRect(
    val slotId: Int,
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
) {
    val right: Int get() = left + width
    val bottom: Int get() = top + height

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x < right && y >= top && y < bottom
}

data class DashboardLayoutSpec(
    val id: String,
    val name: String,
    val slots: List<SlotRect>,
    val defaultDockPosition: DockPosition = DockPosition.BOTTOM
)
