package com.mosaddiqdev.studylock

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class AppInfo(val packageName: String, val label: String, val icon: ImageBitmap)

/** Apps with a home screen icon, sorted by name, without Study Lock itself. */
fun installedApps(context: Context): List<AppInfo> {
    val packageManager = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val iconPixels = (40 * context.resources.displayMetrics.density).toInt()
    return packageManager.queryIntentActivities(launcher, 0)
        .filter { it.activityInfo.packageName != context.packageName }
        .distinctBy { it.activityInfo.packageName }
        .map {
            AppInfo(
                packageName = it.activityInfo.packageName,
                label = it.loadLabel(packageManager).toString(),
                icon = it.loadIcon(packageManager).toBitmap(iconPixels, iconPixels).asImageBitmap(),
            )
        }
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
