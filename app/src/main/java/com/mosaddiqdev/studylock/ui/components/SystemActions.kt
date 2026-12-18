package com.mosaddiqdev.studylock.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

fun Context.packageUri(): Uri = Uri.parse("package:$packageName")

/** Opens a system settings page, or plain Settings on phones that leave that page out. */
fun Context.openSettings(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

fun Context.openAppInfo() =
    openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri()))

fun Context.share(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}
