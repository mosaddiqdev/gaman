package com.mosaddiqdev.studylock

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun PermissionsScreen(permissions: Permissions, onDone: () -> Unit) {
    val context = LocalContext.current
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // After a refusal Android stops showing the dialog, so fall back to Settings.
        if (!granted) context.openAppInfo()
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                text = stringResource(R.string.permissions_title),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(top = 32.dp).semantics { heading() },
            )
            Text(
                text = stringResource(R.string.permissions_help),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
            )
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
            Text(stringResource(R.string.restricted_help), modifier = Modifier.padding(top = 20.dp))
            TextButton(onClick = { context.openAppInfo() }) { Text(stringResource(R.string.open_app_info)) }
            Text(
                text = stringResource(R.string.brand_help),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
        PrimaryButton(stringResource(R.string.done), onDone, Modifier.padding(vertical = 12.dp))
    }
}

@Composable
private fun PermissionRow(title: Int, reason: Int, granted: Boolean, onAllow: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp).padding(vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(reason),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (granted) {
            Text(stringResource(R.string.allowed), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            TextButton(onClick = onAllow) { Text(stringResource(R.string.allow)) }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
