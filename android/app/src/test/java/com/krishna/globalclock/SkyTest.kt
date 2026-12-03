package com.krishna.globalclock

import com.krishna.globalclock.core.Sky
import org.junit.Assert.*
import org.junit.Test

class SkyTest {
    /** Rise 13:41, set 01:17 the same civil day → 01:17 + (24:00 − 13:41) = 11h 36m. */
    @Test fun setBeforeRiseWrapsMidnight() = assertEquals(11L * 60 + 36, Sky.moonPresence(13 * 60L + 41, 60L + 17, null))
    @Test fun sameDayRiseThenSet() = assertEquals(300L, Sky.moonPresence(600, 900, null))
    @Test fun onlyRise() = assertEquals(1440L - 1000, Sky.moonPresence(1000, null, null))
    @Test fun onlySet() = assertEquals(200L, Sky.moonPresence(null, 200, null))
    @Test fun neitherUpAllDay() = assertEquals(1440L, Sky.moonPresence(null, null, true))
    @Test fun neitherDownAllDay() = assertEquals(0L, Sky.moonPresence(null, null, false))
    @Test fun neitherUnknown() = assertNull(Sky.moonPresence(null, null, null))
}
