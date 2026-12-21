package com.mosaddiqdev.studylock.data

import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import com.mosaddiqdev.studylock.lock.AdminReceiver
import com.mosaddiqdev.studylock.lock.HoldService

data class Permissions(
    val usageAccess: Boolean,
    val overlay: Boolean,
    val alarms: Boolean,
    val notifications: Boolean,
    val notificationAccess: Boolean,
    val unrestrictedBattery: Boolean,
    val uninstallBlocked: Boolean,
) {
    /** Only these two are required. The others make the lock more reliable. */
    val canLock get() = usageAccess && overlay

    companion object {
        fun read(context: Context) = Permissions(
            usageAccess = hasUsageAccess(context),
            overlay = Settings.canDrawOverlays(context),
            alarms = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms(),
            notifications = context.getSystemService(NotificationManager::class.java).areNotificationsEnabled(),
            notificationAccess = HoldService.isAllowed(context),
            unrestrictedBattery = context.getSystemService(PowerManager::class.java)
                .isIgnoringBatteryOptimizations(context.packageName),
            uninstallBlocked = AdminReceiver.isActive(context),
        )

        @Suppress("DEPRECATION")
        private fun hasUsageAccess(context: Context): Boolean {
            val appOps = context.getSystemService(AppOpsManager::class.java)
            val op = AppOpsManager.OPSTR_GET_USAGE_STATS
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(op, Process.myUid(), context.packageName)
            } else {
                appOps.checkOpNoThrow(op, Process.myUid(), context.packageName)
            }
            return mode == AppOpsManager.MODE_ALLOWED
        }
    }
}
