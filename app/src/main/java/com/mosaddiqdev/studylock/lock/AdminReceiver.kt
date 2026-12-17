package com.mosaddiqdev.studylock.lock

import android.app.admin.DevicePolicyManager
import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.mosaddiqdev.studylock.R

/**
 * Optional. Android will not uninstall an active device admin, and turning it
 * off needs Settings, which is locked during a session. It asks for no powers.
 */
class AdminReceiver : DeviceAdminReceiver() {
    companion object {
        private fun name(context: Context) = ComponentName(context, AdminReceiver::class.java)

        private fun manager(context: Context) = context.getSystemService(DevicePolicyManager::class.java)

        fun isActive(context: Context) = manager(context).isAdminActive(name(context))

        fun request(context: Context) = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, name(context))
            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, context.getString(R.string.admin_explanation))

        fun turnOff(context: Context) = manager(context).removeActiveAdmin(name(context))
    }
}
