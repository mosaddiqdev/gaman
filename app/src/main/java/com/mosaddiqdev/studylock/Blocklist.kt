package com.mosaddiqdev.studylock

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.telecom.TelecomManager

/**
 * Only apps with a home screen icon can be blocked, so system pieces such as
 * the call screen, keyboard and permission dialogs keep working.
 */
class Blocklist(private val context: Context) {
    private val packageManager = context.packageManager
    private val urgent = buildSet {
        context.getSystemService(TelecomManager::class.java).defaultDialerPackage?.let { add(it) }
        addAll(handlers(Intent(AlarmClock.ACTION_SHOW_ALARMS)))
    }
    private val alwaysOpen = urgent + context.packageName +
        handlers(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
    private val allowed = AllowedApps(context).load()

    /** Phone and clock. The lock screen gets out of their way. */
    fun isUrgent(packageName: String) = packageName in urgent

    fun blocks(packageName: String) =
        packageName !in alwaysOpen &&
            packageName !in allowed &&
            packageManager.getLaunchIntentForPackage(packageName) != null

    fun label(packageName: String): String =
        packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()

    private fun handlers(intent: Intent) =
        packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.packageName }
            // Settings registers a fallback home screen. It must not be exempt.
            .filter { it != "com.android.settings" }
}
