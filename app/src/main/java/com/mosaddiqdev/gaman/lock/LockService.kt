package com.mosaddiqdev.gaman.lock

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
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.mosaddiqdev.gaman.MainActivity
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.core.Rules
import com.mosaddiqdev.gaman.data.Friends
import com.mosaddiqdev.gaman.data.SessionState
import com.mosaddiqdev.gaman.data.Store
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject

/** Watches the screen while a session runs and covers blocked apps. */
class LockService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val store by lazy { Store(this) }
    private val apps by lazy { ForegroundApps(this) }
    private val overlay by lazy { LockOverlay(this) }
    private lateinit var blocklist: Blocklist
    private var timesShown = 0
    private val friends by lazy { Friends(this) }
    private val network = Executors.newSingleThreadExecutor()
    private var sent: String? = null
    private var lastSync = 0L
    private var lastAsked = 0L

    private val tick = object : Runnable {
        override fun run() {
            // One failure must not end the ticking, or the phone would quietly stop being locked.
            val next = try {
                step()
            } catch (e: Exception) {
                Log.w("Gaman", "A lock check failed", e)
                2_000L
            }
            if (next != null) handler.postDelayed(this, next)
        }
    }

    /** One check of the screen. Returns how long until the next, or null once the session is over. */
    private fun step(): Long? {
        var session = store.session()
        if (!session.running) {
            // Arms the next alarm, and starts a session that follows straight on.
            overlay.hide()
            Scheduler.sync(this)
            session = store.session()
            if (!session.running) {
                stopSelf()
                return null
            }
        }
        val screenOn = getSystemService(PowerManager::class.java).isInteractive
        if (screenOn) {
            val onScreen = apps.read()
            val blocked = onScreen.firstOrNull { blocklist.blocks(it, session) }
            when {
                // Never sit on top of a phone call or a ringing alarm.
                inPhoneCall() -> overlay.hide()
                blocked != null -> block(blocked)
                onScreen.any(blocklist::isUrgent) -> overlay.hide()
            }
            overlay.update(session.remaining, session.length)
        } else {
            apps.reset()
        }
        sync(session)
        return if (screenOn) 500L else 2_000L
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(this, 1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        blocklist = Blocklist(this)
        HoldService.ensure(this)
        HoldService.sweepNow()
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    /**
     * Every few seconds: looks for an answer to a request, and tells the key
     * holder what changed. With no internet it simply tries again later.
     */
    private fun sync(session: SessionState) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastSync < 10_000 || friends.holder == null) return
        lastSync = now
        val status = status(session)
        // Less often, in case the holder has stopped: then the way out is the short wait instead.
        val askWho = now - lastAsked >= 60_000
        if (askWho) lastAsked = now
        network.execute {
            if (askWho) runCatching { friends.refresh() }
            runCatching { friends.poll(store) }
            val text = status.toString()
            if (text != sent) runCatching { friends.putStatus(status) }.onSuccess { sent = text }
        }
    }

    private fun status(session: SessionState) = JSONObject()
        .put("locked", session.running)
        .put("name", session.name.ifEmpty { getString(R.string.quick_session) })
        // To the minute, so it is not sent again on every small drift.
        .put("since", (session.endsAt - session.length) / 60_000 * 60_000)
        .put("ends", (session.endsAt + 30_000) / 60_000 * 60_000)
        // Only apps that are still installed, by name.
        .put("apps", JSONArray(session.apps.filter { packageManager.getLaunchIntentForPackage(it) != null }.map(blocklist::label).sorted()))
        .put("passesUsed", store.day().passes)
        .put("reasons", JSONArray(store.passReasons))

    private fun inPhoneCall(): Boolean {
        val mode = getSystemService(AudioManager::class.java).mode
        return mode == AudioManager.MODE_RINGTONE || mode == AudioManager.MODE_IN_CALL
    }

    private fun block(packageName: String) {
        // Covered first, so the app cannot be used while the home screen is on its way.
        runCatching { cover(packageName) }.onFailure { Log.w("Gaman", "Could not show the lock screen", it) }
        // Leaving the app pauses games and videos, which an overlay alone would not.
        goHome()
    }

    private fun cover(packageName: String) {
        store.lastBlocked = packageName
        if (overlay.isShowing) return
        val passes = if (store.emergencyApps.isEmpty()) 0 else Rules.passesLeft(store.day())
        overlay.show(
            appName = blocklist.label(packageName),
            sessionName = store.session().name.ifEmpty { getString(R.string.quick_session) },
            passesLeft = passes,
            motivation = motivation(),
            onDismiss = { openGaman(pass = false) },
            onPass = { openGaman(pass = true) },
            icon = runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull(),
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

    private fun openGaman(pass: Boolean) {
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
        // The system may only be restarting the service, with the session still on.
        if (friends.holder != null && !store.session().running) {
            network.execute { runCatching { friends.putStatus(JSONObject().put("locked", false)) } }
        }
        network.shutdown()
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
