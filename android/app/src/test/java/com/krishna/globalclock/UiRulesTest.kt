package com.krishna.globalclock

import com.krishna.globalclock.ui.AboutMail
import com.krishna.globalclock.ui.Accordion
import com.krishna.globalclock.ui.SheetSpace
import com.krishna.globalclock.ui.fmtHM
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class UiRulesTest {
    // 25% bottom clearance — project standard
    @Test fun sheetKeepsAQuarterOfTheScreenClear() = assertEquals(200f, SheetSpace.bottomDp(800f, 48f, false), 0.001f)
    @Test fun tallNavBarWinsOnAShortScreen() = assertEquals(124f, SheetSpace.bottomDp(400f, 100f, false), 0.001f)
    @Test fun keyboardShrinksClearanceTo24dp() = assertEquals(24f, SheetSpace.bottomDp(800f, 48f, true), 0.001f)
    @Test fun negativeInputsNeverGoBelow24dp() = assertEquals(24f, SheetSpace.bottomDp(-5f, -5f, false), 0.001f)

    // Settings accordion — one group open at a time
    @Test fun openingAGroupClosesTheOther() = assertEquals("Logs", Accordion.toggle("Display", "Logs"))
    @Test fun tappingTheOpenGroupClosesIt() = assertNull(Accordion.toggle("Display", "Display"))
    @Test fun allCollapsedThenOpenOne() = assertEquals("Display", Accordion.toggle(null, "Display"))

    // About Me mail
    @Test fun mailSubjectFormat() = assertEquals("[Global Clock 1.0.0] Bug", AboutMail.subject("Global Clock", "1.0.0", "Bug"))

    @Test fun mailBodyCarriesOnlyAppAndDeviceFacts() {
        val at = ZonedDateTime.of(2026, 12, 3, 9, 5, 0, 0, ZoneId.of("Asia/Kolkata"))
        val body = AboutMail.body("Global Clock", "1.0.0", 1000000, "Feedback", at, "Google", "Pixel 8",
            "14", 34, Locale.forLanguageTag("en-IN"))
        assertTrue(body.startsWith("\n\n\n"))   // blank space for the user to write first
        listOf("App: Global Clock", "Version: 1.0.0 (1000000)", "Report type: Feedback",
            "Date-time: 03-Dec-2026 09:05 Asia/Kolkata", "Device: Google Pixel 8",
            "Android: 14 (API 34)", "Locale: en-IN", "screenshot").forEach { assertTrue(it, body.contains(it)) }
    }

    @Test fun defaultFeedbackTypeIsFeedback() {
        assertEquals("Feedback", AboutMail.DEFAULT_TYPE)
        assertEquals(listOf("Suggestion", "Feedback", "Bug", "Error"), AboutMail.TYPES)
    }

    @Test fun durationFormat() {
        assertEquals("11h 06m", fmtHM(666)); assertEquals("0h 00m", fmtHM(0)); assertEquals("24h 00m", fmtHM(1440))
    }
}
