package com.personal.limoplay.map

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.personal.limoplay.diagnostics.CrashLogger

/**
 * Local SQLite store (`limoplay_alerts.db`) for OSM Vietnam seed points, imported GeoJSON/CSV
 * cameras/speed limits, and user-pinned alerts from the car screen.
 */
class SpeedAlertStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE alerts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                lat REAL NOT NULL,
                lon REAL NOT NULL,
                type TEXT NOT NULL,
                speed_limit INTEGER,
                bearing REAL,
                label TEXT NOT NULL,
                source TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_alerts_lat_lon ON alerts (lat, lon)")
        seedDefaults(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS alerts")
        onCreate(db)
    }

    fun queryNearby(lat: Double, lon: Double, radiusDeg: Double = 0.02): List<SpeedAlertPoint> {
        return runCatching {
            val minLat = lat - radiusDeg
            val maxLat = lat + radiusDeg
            val minLon = lon - radiusDeg
            val maxLon = lon + radiusDeg
            readableDatabase.rawQuery(
                "SELECT id, lat, lon, type, speed_limit, bearing, label, source FROM alerts WHERE lat BETWEEN ? AND ? AND lon BETWEEN ? AND ?",
                arrayOf(minLat.toString(), maxLat.toString(), minLon.toString(), maxLon.toString())
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            SpeedAlertPoint(
                                id = cursor.getLong(0),
                                lat = cursor.getDouble(1),
                                lon = cursor.getDouble(2),
                                type = AlertType.fromId(cursor.getString(3)),
                                speedLimitKmh = if (cursor.isNull(4)) null else cursor.getInt(4),
                                bearingDeg = if (cursor.isNull(5)) null else cursor.getDouble(5),
                                label = cursor.getString(6),
                                source = cursor.getString(7)
                            )
                        )
                    }
                }
            }
        }.onFailure { ex ->
            CrashLogger.recordError("SpeedAlertStore", "queryNearby failed", ex)
        }.getOrDefault(emptyList())
    }

    fun insertPoint(point: SpeedAlertPoint): Long {
        return runCatching {
            val cv = ContentValues().apply {
                put("lat", point.lat)
                put("lon", point.lon)
                put("type", point.type.id)
                if (point.speedLimitKmh != null) put("speed_limit", point.speedLimitKmh) else putNull("speed_limit")
                if (point.bearingDeg != null) put("bearing", point.bearingDeg) else putNull("bearing")
                put("label", point.label)
                put("source", point.source)
            }
            writableDatabase.insert("alerts", null, cv)
        }.onFailure { ex ->
            CrashLogger.recordError("SpeedAlertStore", "insertPoint failed", ex)
        }.getOrDefault(-1L)
    }

    fun importPoints(points: List<SpeedAlertPoint>): Int {
        if (points.isEmpty()) return 0
        var inserted = 0
        val db = writableDatabase
        db.beginTransaction()
        try {
            points.forEach { pt ->
                val cv = ContentValues().apply {
                    put("lat", pt.lat)
                    put("lon", pt.lon)
                    put("type", pt.type.id)
                    if (pt.speedLimitKmh != null) put("speed_limit", pt.speedLimitKmh) else putNull("speed_limit")
                    if (pt.bearingDeg != null) put("bearing", pt.bearingDeg) else putNull("bearing")
                    put("label", pt.label)
                    put("source", pt.source)
                }
                if (db.insert("alerts", null, cv) > 0) inserted++
            }
            db.setTransactionSuccessful()
        } catch (ex: Exception) {
            CrashLogger.recordError("SpeedAlertStore", "importPoints failed", ex)
        } finally {
            db.endTransaction()
        }
        return inserted
    }

    fun listAll(limit: Int = 500): List<SpeedAlertPoint> {
        return runCatching {
            readableDatabase.rawQuery(
                "SELECT id, lat, lon, type, speed_limit, bearing, label, source FROM alerts ORDER BY id DESC LIMIT ?",
                arrayOf(limit.toString())
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            SpeedAlertPoint(
                                id = cursor.getLong(0),
                                lat = cursor.getDouble(1),
                                lon = cursor.getDouble(2),
                                type = AlertType.fromId(cursor.getString(3)),
                                speedLimitKmh = if (cursor.isNull(4)) null else cursor.getInt(4),
                                bearingDeg = if (cursor.isNull(5)) null else cursor.getDouble(5),
                                label = cursor.getString(6),
                                source = cursor.getString(7)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun deleteById(id: Long) {
        runCatching { writableDatabase.delete("alerts", "id = ?", arrayOf(id.toString())) }
    }

    private fun seedDefaults(db: SQLiteDatabase) {
        val seeds = listOf(
            SpeedAlertPoint(0, 20.9806, 105.8419, AlertType.SPEED_CAMERA, 60, null, "Giải Phóng - Pháp Vân", "osm_seed"),
            SpeedAlertPoint(0, 21.0285, 105.8048, AlertType.SPEED_LIMIT, 50, null, "Nội đô Hà Nội", "osm_seed"),
            SpeedAlertPoint(0, 20.9235, 105.8620, AlertType.SPEED_LIMIT, 100, null, "Cao tốc Pháp Vân - Cầu Giẽ", "osm_seed"),
            SpeedAlertPoint(0, 10.7938, 106.7525, AlertType.SPEED_CAMERA, 80, null, "Cao tốc TP.HCM - Long Thành", "osm_seed"),
            SpeedAlertPoint(0, 10.7769, 106.7009, AlertType.SPEED_LIMIT, 50, null, "Trung tâm TP.HCM", "osm_seed")
        )
        seeds.forEach { pt ->
            val cv = ContentValues().apply {
                put("lat", pt.lat)
                put("lon", pt.lon)
                put("type", pt.type.id)
                if (pt.speedLimitKmh != null) put("speed_limit", pt.speedLimitKmh) else putNull("speed_limit")
                if (pt.bearingDeg != null) put("bearing", pt.bearingDeg) else putNull("bearing")
                put("label", pt.label)
                put("source", pt.source)
            }
            db.insert("alerts", null, cv)
        }
    }

    companion object {
        private const val DB_NAME = "limoplay_alerts.db"
        private const val DB_VERSION = 1
    }
}
