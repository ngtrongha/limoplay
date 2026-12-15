package com.personal.limoplay.ui.plugin

import com.personal.limoplay.settings.DayNightPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayNightResolverTest {

    @Test
    fun forcePoliciesOverrideCarSensorAndClock() {
        assertFalse(DayNightResolver.resolveNight(DayNightPolicy.FORCE_DAY, carNightSensor = true, hourOfDay = 23))
        assertTrue(DayNightResolver.resolveNight(DayNightPolicy.FORCE_NIGHT, carNightSensor = false, hourOfDay = 12))
    }

    @Test
    fun autoPolicyPrefersCarSensorThenFallsBackToClock() {
        assertTrue(DayNightResolver.resolveNight(DayNightPolicy.AUTO_CAR_OR_CLOCK, carNightSensor = true, hourOfDay = 12))
        assertFalse(DayNightResolver.resolveNight(DayNightPolicy.AUTO_CAR_OR_CLOCK, carNightSensor = false, hourOfDay = 22))
        assertFalse(DayNightResolver.resolveNight(DayNightPolicy.AUTO_CAR_OR_CLOCK, carNightSensor = null, hourOfDay = 6))
        assertFalse(DayNightResolver.resolveNight(DayNightPolicy.AUTO_CAR_OR_CLOCK, carNightSensor = null, hourOfDay = 17))
        assertTrue(DayNightResolver.resolveNight(DayNightPolicy.AUTO_CAR_OR_CLOCK, carNightSensor = null, hourOfDay = 18))
        assertTrue(DayNightResolver.resolveNight(DayNightPolicy.AUTO_CAR_OR_CLOCK, carNightSensor = null, hourOfDay = 5))
    }
}
