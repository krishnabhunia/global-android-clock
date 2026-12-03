package com.krishna.globalclock

import android.app.Application
import com.krishna.globalclock.core.Logger

/** Logger must be ready before any worker runs: the daily update check starts in a cold process. */
class GlobalClockApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Logger.init(this)
    }
}
