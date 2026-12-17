package com.mosaddiqdev.studylock.lock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mosaddiqdev.studylock.data.Store

/** Carries a running session across a restart or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val expected = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (expected && Store(context).session().running) LockService.start(context)
    }
}
