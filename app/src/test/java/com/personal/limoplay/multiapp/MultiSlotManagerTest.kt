package com.personal.limoplay.multiapp

import com.personal.limoplay.spike.OperatingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MultiSlotManagerTest {

    @Test
    fun modeControllerTransitionsCleanlyAndEmitsNoticeOnGracefulFallback() {
        val ctrl = MultiSlotModeController()
        assertEquals(OperatingMode.SAFE_MODE, ctrl.mode.value)
        assertNull(ctrl.fallbackNotice.value)

        assertEquals(OperatingMode.FULL_MODE, ctrl.onPrivilegedChanged(true))
        assertNull(ctrl.fallbackNotice.value)

        assertEquals(OperatingMode.SAFE_MODE, ctrl.onBinderDied())
        assertNotNull(ctrl.fallbackNotice.value)

        ctrl.clearNotice()
        assertNull(ctrl.fallbackNotice.value)
    }
}
