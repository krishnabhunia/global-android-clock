package com.krishna.globalclock

import com.krishna.globalclock.data.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ClockBackupTest {
    private val clocks = listOf(
        ClockPlace("মেদিনীপুর", "West Bengal · India", "Asia/Kolkata", 22.425, 87.319, true, "Home \"clock\"\nবাংলা"),
        ClockPlace("London", "England · United Kingdom", "Europe/London", 51.507, -0.127, false, "Work")
    )
    private val settings = Settings(clockSort = "NAME", clockGroup = "COUNTRY_STATE",
        groupStages = "India\u00022\u0001United Kingdom\u00021", sortDir = "1")
    private fun raw() = ClockBackup.encode(ClockBackup.snapshot(clocks, settings))

    @Test fun completeClockRoundTripPreservesUnicodeAliasesAndListOrder() {
        val restored = ClockBackup.decode(raw())
        assertEquals(clocks, restored.clocks)
        assertEquals("NAME", restored.sort)
        assertEquals("COUNTRY_STATE", restored.group)
        assertEquals(settings.groupStages, restored.stages)
        assertEquals("1", restored.direction)
    }

    @Test fun restoreOnlyChangesClockDisplayPreferences() {
        val existing = Settings(fontDisplay = 24, fontData = 15,
            sunConvention = com.krishna.globalclock.core.Convention.OBSERVATIONAL)
        val restored = ClockBackup.decode(raw()).applyTo(existing)
        assertEquals(existing.fontData, restored.fontData)
        assertEquals(existing.fontDisplay, restored.fontDisplay)
        assertEquals(existing.sunConvention, restored.sunConvention)
        assertEquals(settings.clockSort, restored.clockSort)
        assertFalse(raw().contains("fontData"))
    }

    @Test fun writesItsOwnFormatName() {
        assertEquals(ClockBackup.FORMAT, JSONObject(raw()).getString("format"))
        assertEquals("globalclock-clocks", ClockBackup.FORMAT)
    }

    /** A file exactly as Kalam 1.24.2 writes it (Settings → Clock backup → Back up clocks). */
    private val kalamFile = """{
  "format": "kalam-clocks",
  "version": 1,
  "clocks": [
    {"name": "Kolkata", "region": "West Bengal · India", "timezone": "Asia/Kolkata",
     "latitude": 22.5726, "longitude": 88.3639, "expanded": true, "alias": "Home"},
    {"name": "Tokyo", "region": "Japan", "timezone": "Asia/Tokyo",
     "latitude": 35.6762, "longitude": 139.6503, "expanded": false, "alias": ""}
  ],
  "display": {"sort": "TIME", "group": "CONTINENT", "stages": "Asia\u00020", "direction": "1"}
}"""

    @Test fun readsAKalamClockBackupSoClocksCanMoveAcross() {
        val a = ClockBackup.decode(kalamFile)
        assertEquals(listOf("Home", "Tokyo"), a.clocks.map { it.shown() })
        assertEquals("Asia/Tokyo", a.clocks[1].tz)
        assertEquals(22.5726, a.clocks[0].lat, 0.0)
        assertTrue(a.clocks[0].expanded)
        assertEquals("TIME", a.sort); assertEquals("CONTINENT", a.group); assertEquals("1", a.direction)
        assertEquals(mapOf("Asia" to 0), com.krishna.globalclock.ui.GroupStage.decode(a.stages))
        // Re-saving writes Global Clock's own format with the same content.
        val again = ClockBackup.decode(ClockBackup.encode(a))
        assertEquals(a, again)
    }

    @Test fun rejectsAKalamFileThatIsDamaged() {
        rejected(kalamFile.replace("\"Asia/Tokyo\"", "\"Mars/Base\""))
        rejected(kalamFile.replace("\"latitude\": 22.5726", "\"latitude\": 122.5"))
        rejected(kalamFile.replace("\"version\": 1", "\"version\": 3"))
    }

    private fun rejected(json: String) {
        try { ClockBackup.decode(json); fail("Invalid backup accepted") } catch (_: Exception) { }
    }

    @Test fun rejectsUnsupportedBackupVersionsAndForeignFiles() {
        rejected(JSONObject(raw()).put("version", 2).toString())
        rejected(JSONObject(raw()).put("format", "other-app").toString())
        rejected("not a backup")
        rejected(raw() + " trailing garbage")
    }

    @Test fun rejectsInvalidClockRatherThanPartiallyRestoring() {
        for ((key, value) in listOf("latitude" to 100.0, "longitude" to -181.0,
            "timezone" to "Invalid/Zone", "expanded" to "true", "name" to "", "alias" to "x\u001fy")) {
            val root = JSONObject(raw())
            root.getJSONArray("clocks").getJSONObject(1).put(key, value)
            rejected(root.toString())
        }
    }

    @Test fun rejectsUnknownGroupingAndMissingFields() {
        val root = JSONObject(raw())
        root.getJSONObject("display").put("group", "UNKNOWN")
        rejected(root.toString())
        val missing = JSONObject(raw())
        missing.getJSONArray("clocks").getJSONObject(0).remove("timezone")
        rejected(missing.toString())
    }

    @Test fun boundedInputRejectsOversizedFileAndBadUtf8() {
        try { ClockBackup.read(ByteArray(ClockBackup.MAX_BYTES + 1).inputStream()); fail("Oversized file accepted") }
        catch (_: IllegalArgumentException) { }
        try { ClockBackup.read(byteArrayOf(0xc3.toByte(), 0x28).inputStream()); fail("Bad UTF-8 accepted") }
        catch (_: java.nio.charset.CharacterCodingException) { }
    }

    @Test fun rejectsDuplicateLocationsThatWouldCrashTheClockList() {
        val root = JSONObject(raw())
        val first = root.getJSONArray("clocks").getJSONObject(0)
        root.getJSONArray("clocks").put(JSONObject(first.toString()).put("alias", "copy"))
        rejected(root.toString())
    }

    @Test fun deeplyNestedFileIsRejectedNotAStackOverflowCrash() {
        // StackOverflowError is not an Exception; the restore screen used to crash on such a file.
        try { ClockBackup.decode("[".repeat(200_000)); fail("Nested file accepted") }
        catch (_: IllegalArgumentException) { }
        // Android's org.json accepts 'single quotes' and comments; brackets hidden in them must not
        // fool the scan (the reviewer's bypass: closing brackets in a quoted pad, then deep nesting).
        try { ClockBackup.decode("{'pad':'" + "]".repeat(20_000) + "','b':" + "[".repeat(20_000) + "}"); fail("Bypass accepted") }
        catch (_: IllegalArgumentException) { }
        assertEquals(Int.MAX_VALUE, ClockBackup.nesting("{/*[*/}"))
        assertEquals(3, ClockBackup.nesting(raw()))
        assertEquals(1, ClockBackup.nesting("{\"a\":\"[[[{{{\\\"\"}"))
    }

    @Test fun fileRoundTripAndEmptyBackup() {
        assertEquals(clocks, ClockBackup.read(raw().byteInputStream()).clocks)
        val empty = ClockBackup.snapshot(emptyList(), Settings())
        assertEquals(empty, ClockBackup.decode(ClockBackup.encode(empty)))
    }
}
