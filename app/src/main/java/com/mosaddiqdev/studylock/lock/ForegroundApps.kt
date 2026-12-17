package com.mosaddiqdev.studylock.lock

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/**
 * Tracks which apps are on screen. There can be two in split screen.
 */
class ForegroundApps(context: Context) {
    private val usage = context.getSystemService(UsageStatsManager::class.java)
    private val resumed = mutableMapOf<String, String>() // activity to package
    private var firstRead = true

    fun read(): Set<String> {
        val now = System.currentTimeMillis()
        val since = now - if (firstRead) ONE_HOUR else OVERLAP
        firstRead = false
        // Asking past "now" finds events filed in the future after a clock change.
        val events = usage.queryEvents(since, now + ONE_WEEK) ?: return resumed.values.toSet()
        val event = UsageEvents.Event()
        while (events.getNextEvent(event)) {
            if (event.timeStamp > now) continue
            val activity = "${event.packageName}/${event.className}"
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> resumed[activity] = event.packageName
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> resumed.remove(activity)
            }
        }
        return resumed.values.toSet()
    }

    private companion object {
        const val OVERLAP = 10_000L
        const val ONE_HOUR = 3_600_000L
        const val ONE_WEEK = 7 * 24 * ONE_HOUR
    }
}
