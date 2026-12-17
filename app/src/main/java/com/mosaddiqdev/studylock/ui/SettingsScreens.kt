package com.mosaddiqdev.studylock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Rules

@Composable
fun SettingsScreen(
    username: String,
    missingPermissions: Int,
    uninstallBlocked: Boolean,
    emergencyNames: String,
    exam: String,
    holder: String?,
    leaving: String?,
    onFriends: () -> Unit,
    onRemoveHolder: () -> Unit,
    onName: () -> Unit,
    onPermissions: () -> Unit,
    onUninstallBlock: () -> Unit,
    onEmergency: () -> Unit,
    onGoal: () -> Unit,
    onOffline: () -> Unit,
    onDone: () -> Unit,
) {
    Page(actions = { KeyButton(stringResource(R.string.done), onDone) }) {
        Title(stringResource(R.string.settings))
        ListRow(
            stringResource(R.string.username),
            Modifier.clickable(onClick = onName),
            detail = username.ifEmpty { stringResource(R.string.not_set) },
        )
        ListRow(
            stringResource(R.string.permissions_row),
            Modifier.clickable(onClick = onPermissions),
            detail = if (missingPermissions == 0) {
                stringResource(R.string.all_on)
            } else {
                pluralStringResource(R.plurals.need_attention, missingPermissions, missingPermissions)
            },
        )
        ListRow(
            stringResource(R.string.key_holder),
            Modifier.clickable(onClick = onFriends),
            detail = holder ?: stringResource(R.string.not_set),
        )
        ListRow(
            stringResource(R.string.emergency_apps),
            Modifier.clickable(onClick = onEmergency),
            detail = if (holder != null) {
                stringResource(R.string.needs_code, holder)
            } else {
                emergencyNames.ifEmpty { stringResource(R.string.emergency_none, Rules.PASSES_PER_DAY) }
            },
        )
        if (holder != null) {
            ListRow(
                stringResource(R.string.remove_holder),
                Modifier.clickable(onClick = onRemoveHolder),
                detail = leaving ?: stringResource(R.string.remove_help),
            )
        }
        ListRow(
            stringResource(R.string.my_goal),
            Modifier.clickable(onClick = onGoal),
            detail = exam.ifEmpty { stringResource(R.string.goal_row_help) },
        )
        ListRow(
            stringResource(R.string.offline_row),
            Modifier.clickable(onClick = onOffline),
            detail = stringResource(R.string.offline_row_help),
        )
        ListRow(
            stringResource(R.string.perm_admin),
            Modifier.toggleable(value = uninstallBlocked, role = Role.Switch) { onUninstallBlock() },
            detail = stringResource(R.string.admin_explanation),
        ) { CheckMark(uninstallBlocked) }
    }
}

/** [onLock] is null when it is opened just to read. */
@Composable
fun OfflineScreen(onLock: (() -> Unit)?, onSkip: () -> Unit) {
    Page(
        actions = {
            if (onLock != null) {
                KeyButton(stringResource(R.string.offline_done), onLock)
                KeyButton(stringResource(R.string.offline_skip), onSkip, secondary = true)
            } else {
                KeyButton(stringResource(R.string.done), onSkip)
            }
        },
    ) {
        Title(stringResource(R.string.offline_title), stringResource(R.string.offline_help))
        Step(1, R.string.offline_1, R.string.offline_1_help)
        Step(2, R.string.offline_2, R.string.offline_2_help)
        Step(3, R.string.offline_3, R.string.offline_3_help)
        Text(
            stringResource(R.string.offline_after),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
private fun Step(number: Int, title: Int, help: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
    ) {
        Box(
            Modifier.size(28.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text("$number", style = MaterialTheme.typography.labelLarge) }
        Column {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(help),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
