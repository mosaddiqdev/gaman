package com.mosaddiqdev.studylock.ui.screens.setup

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.data.Permissions
import com.mosaddiqdev.studylock.lock.HoldService
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import com.mosaddiqdev.studylock.ui.theme.Tone
import com.mosaddiqdev.studylock.ui.theme.color

private class Need(val title: Int, val why: Int, val icon: Ph, val on: Boolean, val allow: () -> Unit)

/** Screen 3. What is still off comes first, with a button; what is done sits below with a green tick. */
@Composable
fun PermissionsScreen(permissions: Permissions, action: Int, onBack: (() -> Unit)?, onDone: () -> Unit) {
    val context = LocalContext.current
    var help by rememberSaveable { mutableStateOf(false) }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // After a refusal Android stops showing the dialog, so fall back to Settings.
        if (!granted) context.openAppInfo()
    }
    val needs = listOf(
        Need(R.string.perm_usage, R.string.perm_usage_why, Ph.Eye, permissions.usageAccess) {
            context.openSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        },
        Need(R.string.perm_overlay, R.string.perm_overlay_why, Ph.Stack, permissions.overlay) {
            context.openSettings(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, context.packageUri()))
        },
        Need(R.string.perm_alarm, R.string.perm_alarm_why, Ph.Alarm, permissions.alarms) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, context.packageUri()))
            }
        },
        Need(R.string.perm_notify, R.string.perm_notify_why, Ph.Bell, permissions.notifications) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                context.openAppInfo()
            }
        },
        Need(R.string.perm_hold, R.string.perm_hold_why, Ph.BellSlash, permissions.notificationAccess) {
            val component = android.content.ComponentName(context, HoldService::class.java)
            val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
            // The detail page needs Android 11; older phones, and any that lack it, get the list.
            context.openSettings(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) detail else Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        },
        Need(R.string.perm_battery, R.string.perm_battery_why, Ph.BatteryCharging, permissions.unrestrictedBattery) {
            context.openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        },
    )
    PermissionsContent(needs, action, onBack, onDone, onHelp = { help = true })
    if (help) {
        Sheet(onDismiss = { help = false }) {
            GreyedSheetContent(onOpen = { context.openAppInfo() })
        }
    }
}

@Composable
private fun PermissionsContent(needs: List<Need>, action: Int, onBack: (() -> Unit)?, onDone: () -> Unit, onHelp: () -> Unit) {
    val missing = needs.filter { !it.on }
    val done = needs.filter { it.on }
    Page(
        bar = { TopBar(stringResource(R.string.permissions_row), onBack) },
        footer = { KeyButton(stringResource(action), onDone) },
    ) {
        Text(
            stringResource(R.string.permissions_help),
            style = StudioType.body,
            color = Studio.palette.muted,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Tray {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.n_of_m_on, done.size, needs.size),
                        style = StudioType.title.copy(fontSize = StudioType.sp(22f)),
                        color = Studio.palette.text,
                        modifier = Modifier.weight(1f),
                    )
                    if (missing.isNotEmpty()) {
                        Text(stringResource(R.string.n_to_go, missing.size), style = StudioType.detail, color = Tone.Wait.color())
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    needs.sortedByDescending { it.on }.forEach { need ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (need.on) Tone.Ok.color() else Studio.palette.tile),
                        )
                    }
                }
            }
        }
        if (missing.isNotEmpty()) {
            SectionLabel(stringResource(R.string.needs_you))
            Tray {
                missing.forEachIndexed { index, need ->
                    if (index > 0) TrayDivider()
                    TrayRow(
                        stringResource(need.title),
                        detail = stringResource(need.why),
                        icon = need.icon,
                        tone = Tone.Wait,
                        trailing = { PillButton(stringResource(R.string.allow), need.allow) },
                    )
                }
            }
        }
        if (done.isNotEmpty()) {
            SectionLabel(stringResource(R.string.done))
            Tray {
                done.forEachIndexed { index, need ->
                    if (index > 0) TrayDivider()
                    TrayRow(
                        stringResource(need.title),
                        icon = need.icon,
                        tone = Tone.Ok,
                        trailing = {
                            Icon(painterResource(Ph.CheckBold.res), stringResource(R.string.allowed), tint = Tone.Ok.color(), modifier = Modifier.size(20.dp))
                        },
                    )
                }
            }
        }
        Tray {
            TrayRow(stringResource(R.string.greyed_title), icon = Ph.Question, onClick = onHelp, trailing = { Chevron() })
        }
    }
}

/** Screen 3b, the inside of the help sheet. */
@Composable
fun GreyedSheetContent(onOpen: () -> Unit) {
    SheetTitle(stringResource(R.string.greyed_title))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Studio.palette.tile.copy(alpha = 0.6f)).padding(vertical = 4.dp)) {
        listOf(
            R.string.greyed_1 to R.string.greyed_1_help,
            R.string.greyed_2 to R.string.greyed_2_help,
            R.string.greyed_3 to R.string.greyed_3_help,
        ).forEachIndexed { index, (title, help) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Studio.palette.tray), contentAlignment = Alignment.Center) {
                    Text((index + 1).toString(), style = StudioType.row, color = Studio.palette.text)
                }
                Column {
                    Text(stringResource(title), style = StudioType.row, color = Studio.palette.text)
                    Text(stringResource(help), style = StudioType.detail, color = Studio.palette.muted)
                }
            }
        }
    }
    Text(stringResource(R.string.brand_help), style = StudioType.body, color = Studio.palette.muted, modifier = Modifier.fillMaxWidth())
    KeyButton(stringResource(R.string.open_app_info), onOpen)
}

/** For screenshots: the same page with set values, no system calls. */
@Composable
fun PermissionsPreview(usage: Boolean, overlay: Boolean, alarms: Boolean, notifications: Boolean, battery: Boolean, hold: Boolean = false) {
    val none = {}
    PermissionsContent(
        listOf(
            Need(R.string.perm_usage, R.string.perm_usage_why, Ph.Eye, usage, none),
            Need(R.string.perm_overlay, R.string.perm_overlay_why, Ph.Stack, overlay, none),
            Need(R.string.perm_alarm, R.string.perm_alarm_why, Ph.Alarm, alarms, none),
            Need(R.string.perm_notify, R.string.perm_notify_why, Ph.Bell, notifications, none),
            Need(R.string.perm_hold, R.string.perm_hold_why, Ph.BellSlash, hold, none),
            Need(R.string.perm_battery, R.string.perm_battery_why, Ph.BatteryCharging, battery, none),
        ),
        R.string.next, {}, {}, {},
    )
}
