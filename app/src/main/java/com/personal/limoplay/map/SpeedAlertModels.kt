package com.personal.limoplay.map

enum class AlertType(val id: String, val displayLabel: String) {
    SPEED_CAMERA("speed_camera", "Camera phạt nguội"),
    SPEED_LIMIT("speed_limit", "Biển giới hạn tốc độ"),
    RESIDENTIAL_ZONE("residential_zone", "Khu dân cư");

    companion object {
        fun fromId(raw: String?): AlertType {
            val norm = raw?.trim()?.lowercase().orEmpty()
            return when {
                norm.contains("camera") -> SPEED_CAMERA
                norm.contains("residential") || norm.contains("dan_cu") -> RESIDENTIAL_ZONE
                else -> SPEED_LIMIT
            }
        }
    }
}

data class SpeedAlertPoint(
    val id: Long = 0L,
    val lat: Double,
    val lon: Double,
    val type: AlertType,
    val speedLimitKmh: Int?,
    val bearingDeg: Double? = null,
    val label: String,
    val source: String = "user"
)

data class SpeedAlertState(
    val activeSpeedLimitKmh: Int? = null,
    val isOverSpeed: Boolean = false,
    val nearestCamera: SpeedAlertPoint? = null,
    val distanceToCameraM: Int? = null,
    val shouldAnnounce: Boolean = false,
    val announcementText: String? = null
)
