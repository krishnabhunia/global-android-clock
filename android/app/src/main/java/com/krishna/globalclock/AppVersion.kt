package com.krishna.globalclock

/** Single source for the version shown in the app. tools/ci_version.py rewrites NAME and
 *  RELEASE_DATE on every CI build; version_gate.py fails the build if NAME ever disagrees
 *  with the Gradle versionName. */
object AppVersion {
    const val NAME = "1.1.0"
    const val RELEASE_DATE = "04-Dec-2026"
    const val APP_NAME = "Global Clock"
    const val CONTACT = "kri.subsc@gmail.com"
    /** Contact for API providers' abuse desks (Open-Meteo, Nominatim ask for one). */
    const val USER_AGENT = "GlobalClock/$NAME ($CONTACT)"
}
