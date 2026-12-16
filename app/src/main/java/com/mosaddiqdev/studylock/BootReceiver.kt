package com.mosaddiqdev.studylock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Carries a running session across a restart or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val expected = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (expected && Session(context).remainingMillis() > 0) LockService.start(context)
    }
}
