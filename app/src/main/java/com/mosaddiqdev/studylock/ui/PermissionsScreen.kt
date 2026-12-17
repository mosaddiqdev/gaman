package com.mosaddiqdev.studylock.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.data.Permissions
import com.mosaddiqdev.studylock.lock.AdminReceiver

@Composable
fun PermissionsScreen(permissions: Permissions, onChanged: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // After a refusal Android stops showing the dialog, so fall back to Settings.
        if (!granted) context.openAppInfo()
    }

    Page(actions = { KeyButton(stringResource(R.string.done), onDone) }) {
        Title(stringResource(R.string.permissions_title), stringResource(R.string.permissions_help))
        PermissionRow(R.string.perm_usage, R.string.perm_usage_why, permissions.usageAccess) {
            context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        PermissionRow(R.string.perm_overlay, R.string.perm_overlay_why, permissions.overlay) {
            context.openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, context.packageUri()))
        }
        PermissionRow(R.string.perm_notify, R.string.perm_notify_why, permissions.notifications) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                context.openAppInfo()
            }
        }
        PermissionRow(R.string.perm_battery, R.string.perm_battery_why, permissions.unrestrictedBattery) {
            context.openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
        PermissionRow(R.string.perm_admin, R.string.perm_admin_why, permissions.uninstallBlocked) {
            context.openSettings(AdminReceiver.request(context))
        }
        if (permissions.uninstallBlocked) {
            TextButton(
                onClick = {
                    AdminReceiver.turnOff(context)
                    onChanged()
                },
            ) { Text(stringResource(R.string.admin_off)) }
        }
        Text(stringResource(R.string.restricted_help), modifier = Modifier.padding(top = 20.dp))
        TextButton(onClick = { context.openAppInfo() }) { Text(stringResource(R.string.open_app_info)) }
        Text(
            text = stringResource(R.string.brand_help),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp),
        )
    }
}

@Composable
private fun PermissionRow(title: Int, reason: Int, granted: Boolean, onAllow: () -> Unit) {
    val state = stringResource(if (granted) R.string.allowed else R.string.not_allowed)
    ListRow(
        title = stringResource(title),
        detail = stringResource(reason),
        modifier = Modifier
            .clickable(enabled = !granted, onClickLabel = stringResource(R.string.allow), onClick = onAllow)
            .semantics { stateDescription = state },
    ) { CheckMark(granted) }
}

private fun Context.packageUri() = Uri.parse("package:$packageName")

private fun Context.openAppInfo() =
    openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri()))

private fun Context.openSettings(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Some phones leave out individual settings pages.
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}
