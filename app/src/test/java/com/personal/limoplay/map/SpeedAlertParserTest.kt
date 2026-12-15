package com.personal.limoplay.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeedAlertParserTest {

    @Test
    fun parseGeoJsonAndExportRoundTripsCleanly() {
        val raw = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "geometry": { "type": "Point", "coordinates": [105.8412, 21.0245] },
                  "properties": { "type": "speed_camera", "maxspeed": "60", "bearing": 90, "label": "Cam Giai Phong" }
                },
                {
                  "type": "Feature",
                  "geometry": { "type": "Point", "coordinates": [106.7009, 10.7769] },
                  "properties": { "type": "speed_limit", "speed_limit": 80, "label": "Cao toc LT-DG" }
                }
              ]
            }
        """.trimIndent()

        val parsed = SpeedAlertParser.parseGeoJson(raw)
        assertEquals(2, parsed.size)
        assertEquals(AlertType.SPEED_CAMERA, parsed[0].type)
        assertEquals(60, parsed[0].speedLimitKmh)
        assertEquals(90.0, parsed[0].bearingDeg!!, 0.01)
        assertEquals("Cam Giai Phong", parsed[0].label)

        val exported = SpeedAlertParser.exportGeoJson(parsed)
        val reparsed = SpeedAlertParser.parseGeoJson(exported)
        assertEquals(2, reparsed.size)
        assertEquals(80, reparsed[1].speedLimitKmh)
        assertNull(reparsed[1].bearingDeg)
    }

    @Test
    fun parseCsvSkipsHeaderAndInvalidLines() {
        val csv = """
            lat,lon,type,speed_limit,bearing,label
            21.0285,105.8542,speed_camera,50,180,Cam Hoan Kiem
            invalid,line
            10.8231,106.6297,residential_zone,50,,Khu dan cu
        """.trimIndent()

        val parsed = SpeedAlertParser.parseCsv(csv)
        assertEquals(2, parsed.size)
        assertEquals(AlertType.SPEED_CAMERA, parsed[0].type)
        assertEquals(180.0, parsed[0].bearingDeg!!, 0.01)
        assertEquals(AlertType.RESIDENTIAL_ZONE, parsed[1].type)
        assertNull(parsed[1].bearingDeg)
    }
}
