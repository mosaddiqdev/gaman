package com.mosaddiqdev.studylock.lock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Runs on a scheduled start, and after anything that drops alarms or changes
 * what time it is: a restart, an app update, a new clock or time zone.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Scheduler.sync(context)
}
