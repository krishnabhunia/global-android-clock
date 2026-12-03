package com.krishna.globalclock.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.krishna.globalclock.core.Convention
import com.krishna.globalclock.core.Logger
import com.krishna.globalclock.ui.Ladder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Everything the user can set. Font tiers follow the four-tier ladder (see [Ladder]). */
data class Settings(
    val fontDisplay: Int = Ladder.DEFAULT.display,
    val fontHeader: Int = Ladder.DEFAULT.header,
    val fontSub: Int = Ladder.DEFAULT.sub,
    val fontData: Int = Ladder.DEFAULT.data,
    /** Which sunrise/sunset definition the clock cards show. */
    val sunConvention: Convention = Convention.GEOMETRIC,
    val clockSort: String = "ADDED",     // ADDED|NAME|TIME|COUNTRY|TEMP|AQI|HUM
    val clockGroup: String = "NONE",     // NONE|COUNTRY|CONTINENT|COUNTRY_STATE|CONTINENT_COUNTRY|CONTINENT_COUNTRY_STATE
    val groupStages: String = "",        // path\u0002pos pairs joined by \u0001
    val sortDir: String = "0",           // "0" natural, "1" reversed
    /** Design 1.0.0.D1: collapsed cards show sunrise–sunset and daylight hours only when On. */
    val sunOnCollapsed: Boolean = false
)

/** Per-clock weather snapshot; hum/wind/precip/aqi are optional. */
data class Wx(val temp: Double, val epochMin: Long, val hum: Double? = null,
              val wind: Double? = null, val precip: Double? = null, val aqi: Int? = null)

/** A clock is a frozen snapshot of a place: name, region line, IANA zone and coordinates. */
data class ClockPlace(val name: String, val region: String, val tz: String,
                      val lat: Double, val lon: Double,
                      val expanded: Boolean = false,   // per-clock, persisted
                      val alias: String = "") {        // user rename; "" = original
    fun shown(): String = alias.ifBlank { name }
}

/** Pure settings codec: key/value pairs, so fields can be added without breaking old data.
 *  Every field is decoded on its own — one damaged value falls back to its default and the
 *  rest are kept. */
object SettingsCodec {
    private const val FS = "\u001F"   // between pairs
    private const val GS = "\u001D"   // between key and value
    val SORTS = setOf("ADDED", "NAME", "TIME", "COUNTRY", "TEMP", "AQI", "HUM")
    val GROUPS = setOf("NONE", "COUNTRY", "CONTINENT", "COUNTRY_STATE",
        "CONTINENT_COUNTRY", "CONTINENT_COUNTRY_STATE")

    fun encode(s: Settings): String = listOf(
        "fontDisplay" to s.fontDisplay, "fontHeader" to s.fontHeader,
        "fontSub" to s.fontSub, "fontData" to s.fontData,
        "sunConvention" to s.sunConvention.name,
        "clockSort" to s.clockSort, "clockGroup" to s.clockGroup,
        "groupStages" to s.groupStages.replace(FS, " ").replace(GS, " "),
        "sortDir" to s.sortDir,
        "sunOnCollapsed" to (if (s.sunOnCollapsed) "1" else "0")
    ).joinToString(FS) { (k, v) -> "$k$GS$v" }

    fun decode(raw: String?): Settings {
        if (raw.isNullOrEmpty()) return Settings()
        val m = HashMap<String, String>()
        for (pair in raw.split(FS)) {
            val i = pair.indexOf(GS)
            if (i > 0) m[pair.substring(0, i)] = pair.substring(i + 1)
        }
        val d = Settings()
        // Fonts are only accepted as a complete valid ladder; a half-valid set would break the
        // ">= 1 pt between tiers" rule the steppers rely on.
        val fonts = listOf("fontDisplay", "fontHeader", "fontSub", "fontData").map { m[it]?.toIntOrNull() }
        val ladder = if (fonts.all { it != null } && validLadder(fonts.map { it!! }))
            Ladder.L(fonts[0]!!, fonts[1]!!, fonts[2]!!, fonts[3]!!) else Ladder.DEFAULT
        return Settings(
            ladder.display, ladder.header, ladder.sub, ladder.data,
            m["sunConvention"]?.let { v -> Convention.entries.firstOrNull { it.name == v } } ?: d.sunConvention,
            m["clockSort"]?.takeIf { it in SORTS } ?: d.clockSort,
            m["clockGroup"]?.takeIf { it in GROUPS } ?: d.clockGroup,
            m["groupStages"] ?: d.groupStages,
            m["sortDir"]?.takeIf { it == "0" || it == "1" } ?: d.sortDir,
            when (m["sunOnCollapsed"]) { "1" -> true; "0" -> false; else -> d.sunOnCollapsed })
    }

    fun validLadder(v: List<Int>): Boolean =
        v.size == 4 && v.indices.all { v[it] in Ladder.RANGES.getValue(it).min..Ladder.RANGES.getValue(it).max } &&
            (0..2).all { v[it] >= v[it + 1] + 1 }
}

// A damaged prefs file would otherwise throw from every read and crash the app on each launch.
// Reset to defaults instead (clocks can be restored from a backup file).
private val Context.store by preferencesDataStore(name = "globalclock_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { e ->
        Logger.e("Prefs", "settings file corrupt — reset to defaults", e); emptyPreferences() })

object Prefs {
    private val K_SETTINGS = stringPreferencesKey("settings_v1")
    private val K_CLOCKS = stringPreferencesKey("clocks_v1")
    private val K_TEMPS = stringPreferencesKey("clock_temps_v1")
    private val K_INCLUDE_BETA = booleanPreferencesKey("include_beta_updates")
    const val MAX_CLOCKS = 100

    private const val FS = "\u001F"; private const val RS = "\u001E"

    fun includeBetaFlow(ctx: Context): Flow<Boolean> = ctx.store.data.map { it[K_INCLUDE_BETA] ?: false }
    suspend fun includeBeta(ctx: Context): Boolean = ctx.store.data.first()[K_INCLUDE_BETA] ?: false
    suspend fun setIncludeBeta(ctx: Context, enabled: Boolean) { ctx.store.edit { it[K_INCLUDE_BETA] = enabled } }

    fun settingsFlow(ctx: Context): Flow<Settings> =
        ctx.store.data.map { SettingsCodec.decode(it[K_SETTINGS]) }

    suspend fun writeSettings(ctx: Context, s: Settings) {
        try { ctx.store.edit { it[K_SETTINGS] = SettingsCodec.encode(s) } }
        catch (t: Throwable) { Logger.e("Prefs", "settings write failed", t); throw t }
    }

    /** Read-modify-write in one transaction, so two quick taps cannot lose each other's change. */
    suspend fun updateSettings(ctx: Context, change: (Settings) -> Settings) {
        try { ctx.store.edit { it[K_SETTINGS] = SettingsCodec.encode(change(SettingsCodec.decode(it[K_SETTINGS]))) } }
        catch (t: Throwable) { Logger.e("Prefs", "settings update failed", t); throw t }
    }

    fun clocksFlow(ctx: Context) = ctx.store.data.map { p -> decodeClocks(p[K_CLOCKS] ?: "") }

    suspend fun readClocks(ctx: Context): List<ClockPlace> =
        decodeClocks(ctx.store.data.first()[K_CLOCKS] ?: "")

    suspend fun writeClocks(ctx: Context, list: List<ClockPlace>) {
        ctx.store.edit { p -> p[K_CLOCKS] = encodeClocks(list) }
    }

    fun encodeClocks(list: List<ClockPlace>) = list.joinToString(RS) {
        listOf(it.name.replace(FS, " ").replace(RS, " "),
               it.region.replace(FS, " ").replace(RS, " "),
               it.tz, it.lat.toString(), it.lon.toString(),
               it.expanded.toString(), it.alias.replace(FS, " ").replace(RS, " ")).joinToString(FS) }

    suspend fun clockArchive(ctx: Context): ClockArchive {
        val p = ctx.store.data.first()
        return ClockBackup.snapshot(decodeClocks(p[K_CLOCKS] ?: ""), SettingsCodec.decode(p[K_SETTINGS]))
    }

    /** Restore the entire clock list and its display settings in one transaction. */
    suspend fun restoreClocks(ctx: Context, archive: ClockArchive) {
        ClockBackup.encode(archive) // validate before changing any persisted data
        ctx.store.edit { p ->
            p[K_CLOCKS] = encodeClocks(archive.clocks)
            p[K_SETTINGS] = SettingsCodec.encode(archive.applyTo(SettingsCodec.decode(p[K_SETTINGS])))
        }
    }

    fun tempsFlow(ctx: Context) = ctx.store.data.map { decodeTemps(it[K_TEMPS] ?: "") }

    suspend fun readTemps(ctx: Context): Map<String, Wx> =
        decodeTemps(ctx.store.data.first()[K_TEMPS] ?: "")

    suspend fun writeTemps(ctx: Context, m: Map<String, Wx>) {
        ctx.store.edit { p -> p[K_TEMPS] = encodeTemps(m) }
    }

    fun encodeTemps(m: Map<String, Wx>): String = m.entries.joinToString(RS) { (k, w) ->
        listOf(k, w.temp.toString(), w.epochMin.toString(),
            w.hum?.toString() ?: "", w.wind?.toString() ?: "",
            w.precip?.toString() ?: "", w.aqi?.toString() ?: "").joinToString(FS) }

    /** Row-safe; 3-field rows upgrade with null extras, full rows carry 7. */
    fun decodeTemps(raw: String): Map<String, Wx> =
        if (raw.isBlank()) emptyMap() else raw.split(RS).mapNotNull { row ->
            try {
                val p = row.split(FS)
                p[0] to Wx(p[1].toDouble(), p[2].toLong(),
                    p.getOrNull(3)?.toDoubleOrNull(), p.getOrNull(4)?.toDoubleOrNull(),
                    p.getOrNull(5)?.toDoubleOrNull(), p.getOrNull(6)?.toIntOrNull())
            } catch (t: Throwable) { null }
        }.toMap()

    /** One bad row never kills the list. */
    fun decodeClocks(raw: String): List<ClockPlace> =
        if (raw.isBlank()) emptyList() else raw.split(RS).mapNotNull { row ->
            try {
                val p = row.split(FS)
                ClockPlace(p[0], p.getOrElse(1) { "" }, p[2], p[3].toDouble(), p[4].toDouble(),
                    p.getOrElse(5) { "false" }.toBoolean(), p.getOrElse(6) { "" })
            } catch (t: Throwable) { null }
        }
}
