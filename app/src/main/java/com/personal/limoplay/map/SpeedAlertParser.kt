package com.personal.limoplay.map

import org.json.JSONArray
import org.json.JSONObject

/**
 * Parses and exports speed limit & camera points in GeoJSON FeatureCollection and CSV formats.
 */
object SpeedAlertParser {

    fun parseGeoJson(raw: String, source: String = "import_geojson"): List<SpeedAlertPoint> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            val features = root.optJSONArray("features") ?: return emptyList()
            buildList {
                for (i in 0 until features.length()) {
                    val f = features.optJSONObject(i) ?: continue
                    val geom = f.optJSONObject("geometry") ?: continue
                    if (!geom.optString("type").equals("Point", ignoreCase = true)) continue
                    val coords = geom.optJSONArray("coordinates") ?: continue
                    if (coords.length() < 2) continue
                    val lon = coords.optDouble(0, Double.NaN)
                    val lat = coords.optDouble(1, Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue

                    val props = f.optJSONObject("properties") ?: JSONObject()
                    val type = AlertType.fromId(props.optString("type", props.optString("highway", "speed_limit")))
                    val limit = parsePositiveInt(props.opt("speed_limit") ?: props.opt("maxspeed"))
                    val bearing = props.opt("bearing")?.toString()?.toDoubleOrNull()
                    val label = props.optString("label", props.optString("name", type.displayLabel))
                        .ifBlank { type.displayLabel }

                    add(
                        SpeedAlertPoint(
                            lat = lat,
                            lon = lon,
                            type = type,
                            speedLimitKmh = limit,
                            bearingDeg = bearing,
                            label = label,
                            source = source
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun parseCsv(raw: String, source: String = "import_csv"): List<SpeedAlertPoint> {
        if (raw.isBlank()) return emptyList()
        return buildList {
            raw.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .forEach { line ->
                    val cols = line.split(',')
                    if (cols.size < 2) return@forEach
                    val lat = cols[0].trim().toDoubleOrNull() ?: return@forEach
                    val lon = cols[1].trim().toDoubleOrNull() ?: return@forEach
                    val type = AlertType.fromId(cols.getOrNull(2))
                    val limit = parsePositiveInt(cols.getOrNull(3))
                    val bearing = cols.getOrNull(4)?.trim()?.toDoubleOrNull()
                    val label = cols.getOrNull(5)?.trim().orEmpty().ifBlank { type.displayLabel }
                    add(
                        SpeedAlertPoint(
                            lat = lat,
                            lon = lon,
                            type = type,
                            speedLimitKmh = limit,
                            bearingDeg = bearing,
                            label = label,
                            source = source
                        )
                    )
                }
        }
    }

    fun exportGeoJson(points: List<SpeedAlertPoint>): String {
        val features = JSONArray()
        points.forEach { pt ->
            val props = JSONObject().apply {
                put("type", pt.type.id)
                pt.speedLimitKmh?.let { put("speed_limit", it) }
                pt.bearingDeg?.let { put("bearing", it) }
                put("label", pt.label)
                put("source", pt.source)
            }
            val geom = JSONObject().apply {
                put("type", "Point")
                put("coordinates", JSONArray().apply {
                    put(pt.lon)
                    put(pt.lat)
                })
            }
            features.put(
                JSONObject().apply {
                    put("type", "Feature")
                    put("geometry", geom)
                    put("properties", props)
                }
            )
        }
        return JSONObject().apply {
            put("type", "FeatureCollection")
            put("features", features)
        }.toString(2)
    }

    private fun parsePositiveInt(raw: Any?): Int? {
        val digits = raw?.toString()?.trim()?.takeWhile { it.isDigit() } ?: return null
        val v = digits.toIntOrNull() ?: return null
        return v.takeIf { it in 10..150 }
    }
}
