package com.mosaddiqdev.gaman.lock

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.mosaddiqdev.gaman.MainActivity
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.core.Due
import com.mosaddiqdev.gaman.core.Schedule
import com.mosaddiqdev.gaman.data.Friends
import com.mosaddiqdev.gaman.data.Permissions
import com.mosaddiqdev.gaman.data.Store
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

/** Keeps the phone in step with the saved schedule. Safe to call at any time. */
object Scheduler {
    private const val MISSED = 2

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
                val key = due.key
                val left = Duration.between(now, due.end).toMillis()
                val hasHolder = Friends(context).holder != null
                when (Schedule.due(key, store.skipped, store.missed, hasHolder, left, Permissions.read(context).canLock)) {
                    Due.Lock -> {
                        store.startSession(due.plan.name, due.plan.apps, left, key, due.plan.notifyApps)
                        running = true
                    }
                    Due.NoHolder -> {
                        store.missed = key
                        sayItDidNotStart(context, due.plan.name, R.string.missed_text)
                    }
                    Due.NotReady -> if (store.unready != key) {
                        store.unready = key
                        sayItDidNotStart(context, due.plan.name, R.string.unready_text)
                    }
                    Due.Leave -> {}
                }
            }
        }
        if (running) {
            try {
                LockService.start(context)
            } catch (e: IllegalStateException) {
                // Android 12 and up can refuse a start from the background. Opening the app starts it.
                Log.w("Gaman", "Could not start the lock", e)
            }
        }
        arm(context, Schedule.next(current, now)?.start)
    }

    private fun sayItDidNotStart(context: Context, name: String, why: Int) {
        val notifications = context.getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(
            NotificationChannel("missed", context.getString(R.string.channel_missed), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val text = context.getString(why)
        notifications.notify(
            MISSED,
            Notification.Builder(context, "missed")
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(context.getString(R.string.missed_title, name))
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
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
