package com.personal.limoplay.map

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin evaluator matching current vehicle position, speed, and bearing
 * against nearby speed limit / camera points with anti-spam voice cooldown.
 */
class SpeedAlertEngine(private val cooldownMs: Long = 20_000L) {
    private var lastAnnouncedKey: String? = null
    private var lastAnnouncedAtMs: Long = 0L

    fun evaluate(
        lat: Double,
        lon: Double,
        bearingDeg: Double?,
        speedKmh: Int,
        nearbyPoints: List<SpeedAlertPoint>,
        offsetKmh: Int = 5,
        cameraAlertDistM: Int = 500,
        nowMs: Long = System.currentTimeMillis()
    ): SpeedAlertState {
        val directionalMatches = nearbyPoints.mapNotNull { pt ->
            val distM = haversineMeters(lat, lon, pt.lat, pt.lon)
            if (!matchesDirection(bearingDeg, pt.bearingDeg)) return@mapNotNull null
            pt to distM
        }

        val nearestCameraPair = directionalMatches
            .filter { (pt, distM) -> pt.type == AlertType.SPEED_CAMERA && distM <= cameraAlertDistM }
            .minByOrNull { it.second }

        val nearestLimitPair = directionalMatches
            .filter { (pt, distM) -> pt.speedLimitKmh != null && distM <= 1500.0 }
            .minByOrNull { it.second }

        val activeLimit = nearestCameraPair?.first?.speedLimitKmh ?: nearestLimitPair?.first?.speedLimitKmh
        val overSpeed = activeLimit != null && speedKmh > (activeLimit + offsetKmh)

        val (announceKey, announceText) = when {
            overSpeed -> {
                "overspeed:$activeLimit" to "Bạn đang vượt tốc độ giới hạn $activeLimit ki lô mét trên giờ"
            }
            nearestCameraPair != null -> {
                val distRounded = ((nearestCameraPair.second.toInt() + 49) / 50) * 50
                val pt = nearestCameraPair.first
                val limitNote = pt.speedLimitKmh?.let { ", giới hạn $it" }.orEmpty()
                "cam:${pt.id}:${pt.lat}:${pt.lon}" to "Phía trước ${distRounded} mét có camera phạt nguội$limitNote"
            }
            else -> null to null
        }

        val shouldAnnounce = announceKey != null &&
            (announceKey != lastAnnouncedKey || (nowMs - lastAnnouncedAtMs) >= cooldownMs)

        if (shouldAnnounce) {
            lastAnnouncedKey = announceKey
            lastAnnouncedAtMs = nowMs
        }

        return SpeedAlertState(
            activeSpeedLimitKmh = activeLimit,
            isOverSpeed = overSpeed,
            nearestCamera = nearestCameraPair?.first,
            distanceToCameraM = nearestCameraPair?.second?.toInt(),
            shouldAnnounce = shouldAnnounce,
            announcementText = if (shouldAnnounce) announceText else null
        )
    }

    companion object {
        fun matchesDirection(vehicleBearing: Double?, pointBearing: Double?, toleranceDeg: Double = 45.0): Boolean {
            if (vehicleBearing == null || pointBearing == null) return true
            val diff = abs(((vehicleBearing - pointBearing + 540.0) % 360.0) - 180.0)
            return diff <= toleranceDeg
        }

        fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }
    }
}
