package com.mosaddiqdev.studylock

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

/** Watches the screen while a session runs and covers blocked apps. */
class LockService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val session by lazy { Session(this) }
    private val apps by lazy { ForegroundApps(this) }
    private val overlay by lazy { LockOverlay(this) }
    private lateinit var blocklist: Blocklist

    private val tick = object : Runnable {
        override fun run() {
            val remaining = session.remainingMillis()
            if (remaining == 0L) {
                stopSelf()
                return
            }
            val screenOn = getSystemService(PowerManager::class.java).isInteractive
            if (screenOn) {
                val onScreen = apps.read()
                val blocked = onScreen.firstOrNull(blocklist::blocks)
                when {
                    // Never sit on top of a call or a ringing alarm.
                    inCall() || onScreen.any(blocklist::isUrgent) -> overlay.hide()
                    blocked != null -> block(blocked)
                }
                overlay.update(remaining)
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

    private fun inCall() = getSystemService(AudioManager::class.java).mode != AudioManager.MODE_NORMAL

    private fun block(packageName: String) {
        // Leaving the app pauses games and videos, which an overlay alone would not.
        goHome()
        overlay.show(blocklist.label(packageName), onDismiss = ::goHome)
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
            .setWhen(System.currentTimeMillis() + session.remainingMillis())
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
            Session(context).stop()
            context.stopService(Intent(context, LockService::class.java))
        }
    }
}
