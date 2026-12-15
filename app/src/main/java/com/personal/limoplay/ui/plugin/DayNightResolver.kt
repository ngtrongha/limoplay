package com.personal.limoplay.ui.plugin

import com.personal.limoplay.settings.DayNightPolicy
import java.util.Calendar

object DayNightResolver {
    fun resolveNight(
        policy: DayNightPolicy,
        carNightSensor: Boolean?,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Boolean {
        return when (policy) {
            DayNightPolicy.FORCE_DAY -> false
            DayNightPolicy.FORCE_NIGHT -> true
            DayNightPolicy.AUTO_CAR_OR_CLOCK -> carNightSensor ?: (hourOfDay < 6 || hourOfDay >= 18)
        }
    }
}
