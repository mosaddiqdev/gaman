package com.mosaddiqdev.studylock.lock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.mosaddiqdev.studylock.core.Schedule
import com.mosaddiqdev.studylock.data.Store
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

/** Keeps the phone in step with the saved schedule. Safe to call at any time. */
object Scheduler {
    fun sync(context: Context) {
        val store = Store(context)
        val now = LocalDateTime.now()
        var running = store.session().running

        val plans = store.plans
        val current = plans.filterNot { Schedule.isOver(it, now) }
        if (current.size != plans.size) store.plans = current

        if (!running) {
            val due = Schedule.active(current, now)
            if (due != null) {
                val key = "${due.plan.id}@${due.start}"
                val left = Duration.between(now, due.end).toMillis()
                if (key != store.skipped && left > 1_000) {
                    store.startSession(due.plan.name, due.plan.apps, left, key, due.plan.notifyApps)
                    running = true
                }
            }
        }
        if (running) {
            try {
                LockService.start(context)
            } catch (e: IllegalStateException) {
                // Android 12 and up can refuse a start from the background. Opening the app starts it.
                Log.w("StudyLock", "Could not start the lock", e)
            }
        }
        arm(context, Schedule.next(current, now)?.start)
    }

    private fun arm(context: Context, at: LocalDateTime?) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, BootReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        alarms.cancel(intent)
        if (at == null) return
        val time = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent)
        } else {
            // Android 12 lets the user take exact alarms away. Late is better than never.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent)
        }
    }
}
