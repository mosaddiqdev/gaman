package com.mosaddiqdev.gaman.lock

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.mosaddiqdev.gaman.data.Store

/**
 * While a session runs, snoozes notifications from apps that may not notify. A snoozed
 * notification isn't lost: Android shows it again when the session is due to end.
 */
class HoldService : NotificationListenerService() {
    private val store by lazy { Store(this) }
    private val blocklist by lazy { Blocklist(this) }

    override fun onListenerConnected() {
        instance = this
        sweep()
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = hold(sbn)

    /** Holds what is already in the shade, for a session that has just started. */
    private fun sweep() {
        try {
            activeNotifications?.forEach(::hold)
        } catch (e: SecurityException) {
            // Access was taken away while this ran.
        }
    }

    private fun hold(sbn: StatusBarNotification) {
        val session = store.session()
        if (!session.running) return
        // Calls, alarms, directions and playing music are never held, nor anything that is ongoing.
        val category = sbn.notification.category
        if (sbn.isOngoing || category in NEVER) return
        if (!blocklist.holds(sbn.packageName, session)) return
        try {
            snoozeNotification(sbn.key, session.remaining + 1_000)
        } catch (e: RuntimeException) {
            // The notification went away first.
        }
    }

    companion object {
        private val NEVER = setOf(
            Notification.CATEGORY_CALL,
            Notification.CATEGORY_ALARM,
            Notification.CATEGORY_NAVIGATION,
            Notification.CATEGORY_TRANSPORT,
            Notification.CATEGORY_EVENT,
        )

        @Volatile
        private var instance: HoldService? = null

        fun isAllowed(context: Context) =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

        /** Android sometimes leaves the listener unbound, after an update say. This asks for it back. */
        fun ensure(context: Context) {
            if (isAllowed(context) && instance == null) {
                requestRebind(ComponentName(context, HoldService::class.java))
            }
        }

        /** Called when a session starts. */
        fun sweepNow() = instance?.sweep()
    }
}
