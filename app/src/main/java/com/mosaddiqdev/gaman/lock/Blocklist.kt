package com.mosaddiqdev.gaman.lock

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.provider.Settings
import android.telecom.TelecomManager
import com.mosaddiqdev.gaman.core.Rules
import com.mosaddiqdev.gaman.data.SessionState

/**
 * Only apps with a home screen icon can be blocked, so system pieces such as
 * the call screen, keyboard and permission dialogs keep working.
 */
class Blocklist(private val context: Context) {
    private val packageManager = context.packageManager
    private val alwaysLocked = settingsPackages(context)
    private val urgent = buildSet {
        context.getSystemService(TelecomManager::class.java).defaultDialerPackage?.let { add(it) }
        // Other dialers that came with the phone. Not any installed app that can show a number pad.
        addAll(handlers(Intent(Intent.ACTION_DIAL)).filter(::isSystem))
        addAll(handlers(Intent(AlarmClock.ACTION_SHOW_ALARMS)))
        // Calculators rarely mark this as a default activity, so ask for all of them.
        addAll(handlers(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR), flags = 0))
    }
    private val alwaysOpen = urgent + context.packageName +
        handlers(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))

    /** Phone, clock and calculator. The lock screen gets out of their way. */
    fun isUrgent(packageName: String) = packageName in urgent

    fun blocks(packageName: String, session: SessionState) =
        Rules.isBlocked(
            packageName, session.apps, alwaysOpen - alwaysLocked, alwaysLocked,
            session.passApp, session.grantApps, session.grantAll,
        ) &&
            packageManager.getLaunchIntentForPackage(packageName) != null

    /**
     * Whether a notification from this app waits until the session ends. Phone and clock always
     * come through, and so does anything without a home screen icon, such as the system itself.
     */
    fun holds(packageName: String, session: SessionState) =
        packageName !in alwaysOpen &&
            packageName != session.passApp &&
            !session.grantAll && packageName !in session.grantApps &&
            packageName !in session.notify &&
            packageManager.getLaunchIntentForPackage(packageName) != null

    /** The app's name, or its package if it has just been removed. */
    fun label(packageName: String): String = runCatching {
        packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
    }.getOrDefault(packageName)

    private fun isSystem(packageName: String) = runCatching {
        packageManager.getApplicationInfo(packageName, 0).flags and ApplicationInfo.FLAG_SYSTEM != 0
    }.getOrDefault(false)

    private fun handlers(intent: Intent, flags: Int = PackageManager.MATCH_DEFAULT_ONLY) =
        packageManager.queryIntentActivities(intent, flags)
            .map { it.activityInfo.packageName }

    companion object {
        /** Settings can never be chosen: from there the lock could be switched off. */
        fun settingsPackages(context: Context): Set<String> =
            context.packageManager
                .queryIntentActivities(Intent(Settings.ACTION_SETTINGS), PackageManager.MATCH_DEFAULT_ONLY)
                .map { it.activityInfo.packageName }
                .toSet() - context.packageName
    }
}
