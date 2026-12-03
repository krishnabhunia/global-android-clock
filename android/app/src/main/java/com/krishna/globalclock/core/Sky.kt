package com.krishna.globalclock.core

import android.content.Context
import java.io.File
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Logger.e writes logcat + a capped ring file shown in Settings → Logs. */
object Logger {
    @Volatile private var logFile: File? = null
    private const val MAX_BYTES = 64 * 1024

    fun init(ctx: Context) { logFile = File(ctx.filesDir, "error_log.txt") }

    @Synchronized
    fun e(tag: String, msg: String, t: Throwable? = null) {
        try { android.util.Log.e(tag, msg, t) } catch (_: Throwable) {}
        try {
            val f = logFile ?: return
            val line = "${ZonedDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm"))} | $tag | $msg" +
                    (t?.let { " | ${it.javaClass.simpleName}: ${it.message}" } ?: "") + "\n"
            if (f.exists() && f.length() > MAX_BYTES) {
                val keep = f.readLines().takeLast(120).joinToString("\n")
                f.writeText(keep + "\n")
            }
            f.appendText(line)
        } catch (_: Throwable) { /* logging must never crash the app */ }
    }

    fun readAll(): List<String> = try {
        logFile?.takeIf { it.exists() }?.readLines()?.reversed() ?: emptyList()
    } catch (_: Throwable) { emptyList() }

    /** Returns true on success; a failed wipe keeps the logs (caller logs it). */
    @Synchronized
    fun clear(): Boolean = try { logFile?.writeText(""); true } catch (t: Throwable) { false }
}

/** GEOMETRIC: Sun's centre on the horizon. OBSERVATIONAL: upper limb with refraction. */
enum class Convention { GEOMETRIC, OBSERVATIONAL }

object Sky {
    /** Minutes the moon is above the horizon within the civil day.
     *  rise<set: set-rise · set<rise: (set-00:00)+(24:00-rise) · single event: edge to midnight ·
     *  neither: 1440 or 0 by upAtNoon; null when unknown. Pure & total. */
    fun moonPresence(riseMin: Long?, setMin: Long?, upAtNoon: Boolean?): Long? = when {
        riseMin != null && setMin != null ->
            if (setMin >= riseMin) setMin - riseMin else setMin + (1440 - riseMin)
        riseMin != null -> 1440 - riseMin
        setMin != null -> setMin
        upAtNoon == true -> 1440
        upAtNoon == false -> 0
        else -> null
    }
}
