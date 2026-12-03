package com.krishna.globalclock

import com.krishna.globalclock.core.Convention
import com.krishna.globalclock.data.Settings
import com.krishna.globalclock.data.SettingsCodec
import com.krishna.globalclock.ui.Ladder
import org.junit.Assert.*
import org.junit.Test

class SettingsCodecTest {
    private val full = Settings(fontDisplay = 24, fontHeader = 18, fontSub = 15, fontData = 14,
        sunConvention = Convention.OBSERVATIONAL, clockSort = "AQI", clockGroup = "CONTINENT_COUNTRY",
        groupStages = "Asia\u00022\u0001Asia\u0003India\u00021", sortDir = "1", sunOnCollapsed = true)

    @Test fun roundTripKeepsEveryField() = assertEquals(full, SettingsCodec.decode(SettingsCodec.encode(full)))

    @Test fun emptyOrMissingGivesDefaults() {
        assertEquals(Settings(), SettingsCodec.decode(null))
        assertEquals(Settings(), SettingsCodec.decode(""))
        assertEquals(Settings(), SettingsCodec.decode("garbage without separators"))
    }

    @Test fun oneDamagedValueFallsBackAloneAndKeepsTheRest() {
        val raw = SettingsCodec.encode(full).replace("clockSort\u001DAQI", "clockSort\u001DBOGUS")
        val d = SettingsCodec.decode(raw)
        assertEquals("ADDED", d.clockSort)
        assertEquals("CONTINENT_COUNTRY", d.clockGroup)
        assertEquals(Convention.OBSERVATIONAL, d.sunConvention)
        assertEquals(24, d.fontDisplay)
    }

    @Test fun anInvalidFontLadderFallsBackAsAWhole() {
        // Header not above Sub-header breaks the >= 1 pt rule.
        val raw = SettingsCodec.encode(full.copy(fontHeader = 15, fontSub = 15))
        val d = SettingsCodec.decode(raw)
        assertEquals(Ladder.DEFAULT, Ladder.L(d.fontDisplay, d.fontHeader, d.fontSub, d.fontData))
        assertEquals("AQI", d.clockSort)
    }

    @Test fun unknownKeysFromANewerVersionAreIgnored() {
        val raw = SettingsCodec.encode(full) + "\u001FfutureField\u001Dyes"
        assertEquals(full, SettingsCodec.decode(raw))
    }

    @Test fun separatorsInsideGroupStagesCannotCorruptOtherFields() {
        val nasty = full.copy(groupStages = "a\u001Fb\u001Dc")
        val d = SettingsCodec.decode(SettingsCodec.encode(nasty))
        assertEquals("AQI", d.clockSort); assertEquals("1", d.sortDir)
    }

    @Test fun defaultLadderIsValid() = assertTrue(SettingsCodec.validLadder(
        listOf(Ladder.DEFAULT.display, Ladder.DEFAULT.header, Ladder.DEFAULT.sub, Ladder.DEFAULT.data)))

    // Design 1.0.0.D1 — sun times on collapsed cards are hidden unless switched on
    @Test fun sunOnCollapsedIsOffByDefault() = assertFalse(Settings().sunOnCollapsed)

    @Test fun settingsSavedBy100WithoutTheFieldDecodeAsOff() {
        val old = SettingsCodec.encode(full).split("\u001F").filterNot { it.startsWith("sunOnCollapsed") }.joinToString("\u001F")
        val d = SettingsCodec.decode(old)
        assertFalse(d.sunOnCollapsed)
        assertEquals("AQI", d.clockSort)
    }

    @Test fun sunOnCollapsedRoundTripsBothWays() {
        assertTrue(SettingsCodec.decode(SettingsCodec.encode(Settings(sunOnCollapsed = true))).sunOnCollapsed)
        assertFalse(SettingsCodec.decode(SettingsCodec.encode(Settings(sunOnCollapsed = false))).sunOnCollapsed)
    }

    @Test fun aDamagedSunOnCollapsedValueFallsBackToOff() {
        val raw = SettingsCodec.encode(full).replace("sunOnCollapsed\u001D1", "sunOnCollapsed\u001Dmaybe")
        assertFalse(SettingsCodec.decode(raw).sunOnCollapsed)
        assertEquals(Convention.OBSERVATIONAL, SettingsCodec.decode(raw).sunConvention)
    }
}
