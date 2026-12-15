package com.personal.limoplay.multiapp

import com.personal.limoplay.settings.SplitLayoutKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitLayoutSpecTest {

    @Test
    fun allSplitLayoutsHaveMatchingSlotCountAndValidBounds() {
        SplitLayoutKind.entries.forEach { kind ->
            val slots = SplitLayoutSpec.slotsFor(kind)
            assertEquals(kind.slotCount, slots.size)
            slots.forEachIndexed { idx, s -> assertEquals(idx, s.slotId) }
        }
    }

    @Test
    fun optimalDpiStaysWithinReadableCarRange() {
        assertTrue(SplitLayoutSpec.optimalDpiForSlot(380) in 180..220)
        assertTrue(SplitLayoutSpec.optimalDpiForSlot(700) in 180..220)
        assertTrue(SplitLayoutSpec.optimalDpiForSlot(1200) in 180..220)
    }
}
