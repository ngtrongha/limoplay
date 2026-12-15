package com.personal.limoplay.multiapp

import com.personal.limoplay.settings.SplitLayoutKind
import com.personal.limoplay.ui.plugin.SlotKind
import com.personal.limoplay.ui.plugin.SlotRect

object SplitLayoutSpec {

    fun slotsFor(kind: SplitLayoutKind): List<SlotRect> = when (kind) {
        SplitLayoutKind.SINGLE -> listOf(
            SlotRect(0, 0f, 0f, 1f, 1f, SlotKind.MAP_OR_APP)
        )
        SplitLayoutKind.SPLIT_65_35 -> listOf(
            SlotRect(0, 0f, 0f, 0.65f, 1f, SlotKind.MAP_OR_APP),
            SlotRect(1, 0.65f, 0f, 0.35f, 1f, SlotKind.MEDIA_OR_APP)
        )
        SplitLayoutKind.SPLIT_50_50 -> listOf(
            SlotRect(0, 0f, 0f, 0.50f, 1f, SlotKind.MAP_OR_APP),
            SlotRect(1, 0.50f, 0f, 0.50f, 1f, SlotKind.MEDIA_OR_APP)
        )
        SplitLayoutKind.TRIPLE -> listOf(
            SlotRect(0, 0f, 0f, 0.60f, 1f, SlotKind.MAP_OR_APP),
            SlotRect(1, 0.60f, 0f, 0.40f, 0.50f, SlotKind.MEDIA_OR_APP),
            SlotRect(2, 0.60f, 0.50f, 0.40f, 0.50f, SlotKind.MEDIA_OR_APP)
        )
        SplitLayoutKind.QUAD -> listOf(
            SlotRect(0, 0f, 0f, 0.50f, 0.50f, SlotKind.MAP_OR_APP),
            SlotRect(1, 0.50f, 0f, 0.50f, 0.50f, SlotKind.MEDIA_OR_APP),
            SlotRect(2, 0f, 0.50f, 0.50f, 0.50f, SlotKind.MEDIA_OR_APP),
            SlotRect(3, 0.50f, 0.50f, 0.50f, 0.50f, SlotKind.MEDIA_OR_APP)
        )
    }

    /**
     * Chooses a crisp DPI (180..220) proportional to slot width so phone apps render
     * spaciously on the 10.1" VinFast Limo Green display.
     */
    fun optimalDpiForSlot(slotWidthPx: Int): Int = when {
        slotWidthPx >= 900 -> 220
        slotWidthPx >= 550 -> 200
        else -> 180
    }
}
