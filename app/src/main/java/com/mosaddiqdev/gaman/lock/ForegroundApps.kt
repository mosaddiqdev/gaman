package com.mosaddiqdev.gaman.lock

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/**
 * Tracks which apps are on screen. There can be two in split screen.
 */
class ForegroundApps(context: Context) {
    private val usage = context.getSystemService(UsageStatsManager::class.java)
    private val resumed = mutableMapOf<String, String>() // activity to package
    private var lastRead: Long? = null

    /** Forgets what was on screen, so the next read works it out from the start again. */
    fun reset() {
        resumed.clear()
        lastRead = null
    }

    fun read(): Set<String> {
        val now = System.currentTimeMillis()
        // The first read looks a day back, for an app that has been open a long while. Later ones
        // start where the last one stopped, so a slow tick misses nothing.
        val since = lastRead?.let { minOf(it, now) - OVERLAP } ?: (now - ONE_DAY)
        // Asking past "now" finds events filed in the future after a clock change.
        val events = usage.queryEvents(since, now + ONE_WEEK) ?: return resumed.values.toSet()
        lastRead = now
        val event = UsageEvents.Event()
        while (events.getNextEvent(event)) {
            if (event.timeStamp > now) continue
            val activity = "${event.packageName}/${event.className}"
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> resumed[activity] = event.packageName
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> resumed.remove(activity)
                // Nothing stays on screen through these, even if its own event never came.
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.DEVICE_SHUTDOWN -> resumed.clear()
            }
        }
        return resumed.values.toSet()
    }

    private companion object {
        const val OVERLAP = 10_000L
        const val ONE_DAY = 24 * 3_600_000L
        const val ONE_WEEK = 7 * ONE_DAY
    }
}
