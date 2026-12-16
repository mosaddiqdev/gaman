package com.mosaddiqdev.studylock

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

/** The running study session. Saved to disk so it survives the app being closed. */
class Session(private val context: Context) {
    private val preferences = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun start(minutes: Int) {
        val length = minutes * 60_000L
        preferences.edit()
            .putLong("end_elapsed", SystemClock.elapsedRealtime() + length)
            .putLong("end_clock", System.currentTimeMillis() + length)
            .putInt("boot", bootCount())
            .apply()
    }

    fun stop() = preferences.edit().clear().apply()

    /**
     * Uses time since boot, which changing the phone's clock cannot move.
     * Only after a restart do we have to trust the clock.
     */
    fun remainingMillis(): Long {
        val left = if (preferences.getInt("boot", -1) == bootCount()) {
            preferences.getLong("end_elapsed", 0) - SystemClock.elapsedRealtime()
        } else {
            preferences.getLong("end_clock", 0) - System.currentTimeMillis()
        }
        return left.coerceAtLeast(0)
    }

    private fun bootCount() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
}
