package com.personal.limoplay.multiapp

import android.view.MotionEvent
import com.personal.limoplay.ui.plugin.PxRect

data class RoutedTouch(
    val slotId: Int,
    val localX: Float,
    val localY: Float
)

/**
 * Pure-Kotlin multi-touch router that locks each active pointerId to its starting slot
 * throughout a drag/pinch gesture so dragging across slot borders never breaks scrolling.
 */
class TouchRouter {
    private val pointerToSlot = mutableMapOf<Int, Int>()

    fun route(
        actionMasked: Int,
        pointerId: Int,
        canvasX: Float,
        canvasY: Float,
        slotRects: Map<Int, PxRect>,
        virtualDisplaySizes: Map<Int, Pair<Int, Int>>
    ): RoutedTouch? {
        val targetSlotId = when (actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val hit = slotRects.values.firstOrNull { it.contains(canvasX, canvasY) } ?: return null
                pointerToSlot[pointerId] = hit.slotId
                hit.slotId
            }
            MotionEvent.ACTION_MOVE -> pointerToSlot[pointerId] ?: return null
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                pointerToSlot.remove(pointerId) ?: return null
            }
            else -> pointerToSlot[pointerId] ?: return null
        }

        val rect = slotRects[targetSlotId] ?: return null
        val (vdW, vdH) = virtualDisplaySizes[targetSlotId] ?: (rect.width to rect.height)
        val clampedX = (canvasX - rect.left).coerceIn(0f, (rect.width - 1).coerceAtLeast(0).toFloat())
        val clampedY = (canvasY - rect.top).coerceIn(0f, (rect.height - 1).coerceAtLeast(0).toFloat())
        val lx = clampedX * vdW.toFloat() / rect.width.coerceAtLeast(1).toFloat()
        val ly = clampedY * vdH.toFloat() / rect.height.coerceAtLeast(1).toFloat()
        return RoutedTouch(targetSlotId, lx, ly)
    }

    fun reset() = pointerToSlot.clear()
}
