package com.krishna.globalclock

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Design 1.1.0.D1 (GC5): the app is called "Clock & Temp"; files and package keep their old names. */
class AppNameTest {
    private val manifest = listOf("src/main/AndroidManifest.xml", "android/app/src/main/AndroidManifest.xml")
        .map(::File).first { it.exists() }.readText()

    @Test fun appNameIsClockAndTemp() = assertEquals("Clock & Temp", AppVersion.APP_NAME)

    @Test fun launcherLabelMatchesTheInAppName() {
        val label = Regex("""<application[^>]*android:label="([^"]+)"""").find(manifest)!!.groupValues[1]
        assertEquals(AppVersion.APP_NAME, label.replace("&amp;", "&"))
    }

    @Test fun launcherLabelFitsUnderAnIcon() = assertTrue(AppVersion.APP_NAME.length <= 12)

    @Test fun noScreenOverridesTheLabel() =
        assertFalse(Regex("""<activity[^>]*android:label=""").containsMatchIn(manifest))

    @Test fun downloadFileNameIsUnchangedSoInstalledAppsStillFindUpdates() {
        val json = """[{"tag_name":"v1.2.0","name":"v1.2.0","draft":false,"prerelease":false,
            "html_url":"https://github.com/${com.krishna.globalclock.update.ReleasePolicy.REPO}/releases/tag/v1.2.0",
            "body":"","assets":[{"name":"GlobalClock_1.2.0.zip","state":"uploaded","size":10,"digest":"sha256:${"a".repeat(64)}",
            "browser_download_url":"https://github.com/${com.krishna.globalclock.update.ReleasePolicy.REPO}/releases/download/v1.2.0/GlobalClock_1.2.0.zip"}]}]"""
        assertEquals(1, com.krishna.globalclock.update.ReleasePolicy.parseReleases(json).size)
    }

    @Test fun mailSubjectUsesTheNewName() =
        assertEquals("[Clock & Temp 1.2.0] Feedback", com.krishna.globalclock.ui.AboutMail.subject(AppVersion.APP_NAME, "1.2.0", "Feedback"))
}
