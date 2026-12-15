package com.personal.limoplay.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LimoPlaySettingsTest {

    @Test
    fun enumsParseKnownIdsAndFallbackSafely() {
        assertEquals(DockPosition.LEFT, DockPosition.fromId("left"))
        assertEquals(DockPosition.BOTTOM, DockPosition.fromId("unknown"))

        assertEquals(DayNightPolicy.FORCE_NIGHT, DayNightPolicy.fromId("night"))
        assertEquals(DayNightPolicy.AUTO_CAR_OR_CLOCK, DayNightPolicy.fromId(null))

        assertEquals(PlateType.YELLOW_SERVICE, PlateType.fromId("yellow"))
        assertEquals(PlateType.WHITE_PERSONAL, PlateType.fromId("other"))

        assertEquals(VideoQualityPreset.FHD_1080P_30, VideoQualityPreset.fromId("1080p30"))
        assertEquals(VideoQualityPreset.HD_720P_30, VideoQualityPreset.fromId(null))
    }

    @Test
    fun splitLayoutCyclesThroughAllFivePresets() {
        var cur = SplitLayoutKind.SINGLE
        val visited = mutableListOf(cur)
        repeat(4) {
            cur = cur.next()
            visited.add(cur)
        }
        assertEquals(
            listOf(
                SplitLayoutKind.SINGLE,
                SplitLayoutKind.SPLIT_65_35,
                SplitLayoutKind.SPLIT_50_50,
                SplitLayoutKind.TRIPLE,
                SplitLayoutKind.QUAD
            ),
            visited
        )
        assertEquals(SplitLayoutKind.SINGLE, cur.next())
    }

    @Test
    fun slotPackageCodecRoundTripsAndIgnoresMalformedEntries() {
        val encoded = LimoPlaySlotCodec.encodeSlotPackages(
            mapOf(0 to "vn.vietmap.live", 1 to "com.google.android.youtube", 2 to " ")
        )
        val decoded = LimoPlaySlotCodec.decodeSlotPackages(encoded)
        assertEquals(2, decoded.size)
        assertEquals("vn.vietmap.live", decoded[0])
        assertEquals("com.google.android.youtube", decoded[1])

        assertTrue(LimoPlaySlotCodec.decodeSlotPackages("not-json").isEmpty())
    }
}
