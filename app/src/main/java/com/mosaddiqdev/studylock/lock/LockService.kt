package com.mosaddiqdev.studylock.lock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.mosaddiqdev.studylock.MainActivity
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.data.Store

/** Watches the screen while a session runs and covers blocked apps. */
class LockService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val store by lazy { Store(this) }
    private val apps by lazy { ForegroundApps(this) }
    private val overlay by lazy { LockOverlay(this) }
    private lateinit var blocklist: Blocklist
    private var timesShown = 0

    private val tick = object : Runnable {
        override fun run() {
            var session = store.session()
            if (!session.running) {
                // Arms the next alarm, and starts a session that follows straight on.
                overlay.hide()
                Scheduler.sync(this@LockService)
                session = store.session()
                if (!session.running) {
                    stopSelf()
                    return
                }
            }
            val screenOn = getSystemService(PowerManager::class.java).isInteractive
            if (screenOn) {
                val onScreen = apps.read()
                val blocked = onScreen.firstOrNull { blocklist.blocks(it, session.apps, session.passApp) }
                when {
                    // Never sit on top of a phone call or a ringing alarm.
                    inPhoneCall() -> overlay.hide()
                    blocked != null -> block(blocked)
                    onScreen.any(blocklist::isUrgent) -> overlay.hide()
                }
                overlay.update(session.remaining, session.length)
            }
            handler.postDelayed(this, if (screenOn) 500L else 2_000L)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(this, 1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        blocklist = Blocklist(this)
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    private fun inPhoneCall(): Boolean {
        val mode = getSystemService(AudioManager::class.java).mode
        return mode == AudioManager.MODE_RINGTONE || mode == AudioManager.MODE_IN_CALL
    }

    private fun block(packageName: String) {
        // Leaving the app pauses games and videos, which an overlay alone would not.
        goHome()
        if (overlay.isShowing) return
        val passes = if (store.emergencyApps.isEmpty()) 0 else Rules.passesLeft(store.day())
        overlay.show(
            appName = blocklist.label(packageName),
            sessionName = store.session().name.ifEmpty { getString(R.string.quick_session) },
            passesLeft = passes,
            motivation = motivation(),
            onDismiss = { openStudyLock(pass = false) },
            onPass = { openStudyLock(pass = true) },
        )
    }

    /** One line per lock screen, taking turns, so there is only one thing to read. */
    private fun motivation(): String {
        val profile = store.profile
        val countdown = Rules.daysUntil(profile.examDay, store.today())?.let {
            val exam = profile.exam.ifEmpty { getString(R.string.exam_fallback) }
            resources.getQuantityString(R.plurals.days_to_exam, it.toInt(), exam, it.toInt())
        }
        val session = store.session()
        val minutes = ((store.day().studied + session.length - session.remaining) / 60_000).toInt()
        val studied = if (minutes == 0) {
            null
        } else {
            val time = if (minutes < 60) {
                getString(R.string.minutes, minutes)
            } else {
                getString(R.string.hours_minutes, minutes / 60, minutes % 60)
            }
            getString(R.string.studied_today, time)
        }
        val lines = listOfNotNull(profile.reason.ifEmpty { null }, countdown, studied)
        return if (lines.isEmpty()) "" else lines[timesShown++ % lines.size]
    }

    private fun openStudyLock(pass: Boolean) {
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_PASS, pass)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        )
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun notification(): Notification {
        val channel = NotificationChannel("session", getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, channel.id)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(getString(R.string.notification_title))
            .setContentIntent(open)
            .setWhen(System.currentTimeMillis() + store.session().remaining)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        overlay.hide()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, LockService::class.java))

        fun stop(context: Context) {
            context.stopService(Intent(context, LockService::class.java))
        }
    }
}
