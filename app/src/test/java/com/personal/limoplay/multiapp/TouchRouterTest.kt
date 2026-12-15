package com.personal.limoplay.multiapp

import android.view.MotionEvent
import com.personal.limoplay.ui.plugin.PxRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TouchRouterTest {

    @Test
    fun pointerStaysLockedToInitialSlotWhenDraggingAcrossBoundary() {
        val router = TouchRouter()
        val rects = mapOf(
            0 to PxRect(0, 0, 0, 600, 600),
            1 to PxRect(1, 600, 0, 400, 600)
        )
        val vdSizes = mapOf(
            0 to (600 to 600),
            1 to (800 to 600)
        )

        val down = router.route(MotionEvent.ACTION_DOWN, pointerId = 0, canvasX = 150f, canvasY = 300f, rects, vdSizes)
        assertEquals(0, down?.slotId)
        assertEquals(150f, down!!.localX, 0.01f)

        // Finger drags into slot 1 area -> still routed & clamped to slot 0
        val move = router.route(MotionEvent.ACTION_MOVE, pointerId = 0, canvasX = 750f, canvasY = 300f, rects, vdSizes)
        assertEquals(0, move?.slotId)
        assertEquals(599f, move!!.localX, 0.01f)

        val up = router.route(MotionEvent.ACTION_UP, pointerId = 0, canvasX = 750f, canvasY = 300f, rects, vdSizes)
        assertEquals(0, up?.slotId)

        // After UP, pointer is released
        assertNull(router.route(MotionEvent.ACTION_MOVE, pointerId = 0, canvasX = 750f, canvasY = 300f, rects, vdSizes))
    }

    @Test
    fun scalesCoordinatesToVirtualDisplaySize() {
        val router = TouchRouter()
        val rects = mapOf(1 to PxRect(1, 600, 0, 400, 600))
        val vdSizes = mapOf(1 to (800 to 1200))

        val down = router.route(MotionEvent.ACTION_DOWN, pointerId = 2, canvasX = 800f, canvasY = 300f, rects, vdSizes)
        assertEquals(1, down?.slotId)
        assertEquals(400f, down!!.localX, 0.01f)
        assertEquals(600f, down.localY, 0.01f)
    }
}
