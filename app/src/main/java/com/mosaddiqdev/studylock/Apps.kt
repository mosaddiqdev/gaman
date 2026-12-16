package com.mosaddiqdev.studylock

import android.content.Context
import android.content.Intent

data class AppInfo(val packageName: String, val label: String)

/** Apps with a home screen icon, sorted by name, without Study Lock itself. */
fun installedApps(context: Context): List<AppInfo> {
    val packageManager = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return packageManager.queryIntentActivities(launcher, 0)
        .map { AppInfo(it.activityInfo.packageName, it.loadLabel(packageManager).toString()) }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

class AllowedApps(context: Context) {
    private val preferences = context.getSharedPreferences("rules", Context.MODE_PRIVATE)

    fun load(): Set<String> = preferences.getStringSet(KEY, emptySet()).orEmpty().toSet()

    fun save(packages: Set<String>) {
        preferences.edit().putStringSet(KEY, packages).apply()
    }

    private companion object {
        const val KEY = "allowed_apps"
    }
}
