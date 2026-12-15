package com.personal.limoplay.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedAlertEngineTest {

    @Test
    fun ignoresCameraInOppositeDirectionAndDetectsSameDirection() {
        val engine = SpeedAlertEngine(cooldownMs = 20_000L)
        val camNorth = SpeedAlertPoint(
            id = 1L,
            lat = 21.0020,
            lon = 105.8400,
            type = AlertType.SPEED_CAMERA,
            speedLimitKmh = 60,
            bearingDeg = 0.0,
            label = "Cam North"
        )

        // Vehicle heading South (180 deg) -> ignored
        val opposite = engine.evaluate(
            lat = 21.0000,
            lon = 105.8400,
            bearingDeg = 180.0,
            speedKmh = 55,
            nearbyPoints = listOf(camNorth),
            nowMs = 1000L
        )
        assertNull(opposite.nearestCamera)
        assertFalse(opposite.shouldAnnounce)

        // Vehicle heading North (10 deg) -> ~222m away -> alerts!
        val matching = engine.evaluate(
            lat = 21.0000,
            lon = 105.8400,
            bearingDeg = 10.0,
            speedKmh = 55,
            nearbyPoints = listOf(camNorth),
            nowMs = 2000L
        )
        assertEquals(1L, matching.nearestCamera?.id)
        assertEquals(60, matching.activeSpeedLimitKmh)
        assertTrue(matching.shouldAnnounce)
        assertFalse(matching.isOverSpeed)
    }

    @Test
    fun triggersOverSpeedAndRespectsCooldown() {
        val engine = SpeedAlertEngine(cooldownMs = 20_000L)
        val limitPoint = SpeedAlertPoint(2L, 21.0010, 105.8400, AlertType.SPEED_LIMIT, 60, null, "Limit 60")

        val first = engine.evaluate(21.0000, 105.8400, 0.0, 68, listOf(limitPoint), offsetKmh = 5, nowMs = 10_000L)
        assertTrue(first.isOverSpeed)
        assertTrue(first.shouldAnnounce)

        val withinCooldown = engine.evaluate(21.0002, 105.8400, 0.0, 70, listOf(limitPoint), offsetKmh = 5, nowMs = 15_000L)
        assertTrue(withinCooldown.isOverSpeed)
        assertFalse(withinCooldown.shouldAnnounce)

        val afterCooldown = engine.evaluate(21.0004, 105.8400, 0.0, 70, listOf(limitPoint), offsetKmh = 5, nowMs = 31_000L)
        assertTrue(afterCooldown.shouldAnnounce)
    }
}
