package com.personal.limoplay.ui.plugin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardLayoutSpecTest {

    @Test
    fun slotRectConvertsNormalizedBoundsToPixelRectAndHitTests() {
        val slot = SlotRect(
            slotId = 1,
            left = 0.28f,
            top = 0f,
            width = 0.34f,
            height = 1f,
            kind = SlotKind.MEDIA_OR_APP
        )
        val px = slot.toPxRect(1000, 600)
        assertEquals(280, px.left)
        assertEquals(0, px.top)
        assertEquals(340, px.width)
        assertEquals(600, px.height)

        assertTrue(px.contains(280f, 300f))
        assertTrue(px.contains(619f, 599f))
        assertFalse(px.contains(279f, 300f))
        assertFalse(px.contains(620f, 300f))
    }
}
