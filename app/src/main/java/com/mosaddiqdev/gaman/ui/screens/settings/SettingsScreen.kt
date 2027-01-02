package com.mosaddiqdev.gaman.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.ui.components.*
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import com.mosaddiqdev.gaman.ui.theme.Tone

/** Screens 19 and 19b. Grouped by what it is for: the lock, the friend, the studying. */
@Composable
fun SettingsScreen(
    username: String,
    holder: String?,
    leaving: String?,
    uninstallBlocked: Boolean,
    missingPermissions: Int,
    emergencyNames: String,
    exam: String,
    onBack: () -> Unit,
    onName: () -> Unit,
    onPermissions: () -> Unit,
    onUninstallBlock: () -> Unit,
    onOffline: () -> Unit,
    onEmergency: () -> Unit,
    onFriends: () -> Unit,
    onGoal: () -> Unit,
    onRecovery: () -> Unit,
    onPrivacy: () -> Unit,
) {
    Page(bar = { TopBar(stringResource(R.string.settings), onBack) }) {
        Tray {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Avatar(username.ifEmpty { "?" }, 56)
                Column(Modifier.weight(1f)) {
                    Text(username.ifEmpty { stringResource(R.string.not_set) }, style = StudioType.bar, color = Studio.palette.text)
                    Text(stringResource(R.string.username), style = StudioType.detail, color = Studio.palette.muted)
                }
            }
            TrayDivider(inset = false)
            TrayRow(stringResource(R.string.change_name), icon = Ph.At, onClick = onName, trailing = { Chevron() })
            TrayDivider()
            TrayRow(stringResource(R.string.recovery_row), detail = stringResource(R.string.recovery_row_help), icon = Ph.Password, onClick = onRecovery, trailing = { Chevron() })
        }
        SectionLabel(stringResource(R.string.group_lock))
        Tray {
            TrayRow(
                stringResource(R.string.permissions_row),
                detail = if (missingPermissions == 0) stringResource(R.string.all_on) else pluralStringResource(R.plurals.need_attention, missingPermissions, missingPermissions),
                icon = Ph.ShieldCheck,
                tone = if (missingPermissions == 0) Tone.Neutral else Tone.Wait,
                onClick = onPermissions,
                trailing = { Chevron() },
            )
            TrayDivider()
            TrayRow(
                stringResource(R.string.perm_admin),
                detail = stringResource(R.string.admin_explanation),
                icon = Ph.LockSimple,
                trailing = { Switch(uninstallBlocked, { onUninstallBlock() }, stringResource(R.string.perm_admin)) },
            )
            TrayDivider()
            TrayRow(stringResource(R.string.offline_row), detail = stringResource(R.string.offline_row_help), icon = Ph.WifiSlash, onClick = onOffline, trailing = { Chevron() })
            TrayDivider()
            TrayRow(
                stringResource(R.string.emergency_apps),
                detail = emergencyNames.ifEmpty { stringResource(R.string.emergency_none, 2) },
                icon = Ph.FirstAid,
                onClick = onEmergency,
                trailing = { Chevron() },
            )
        }
        SectionLabel(stringResource(R.string.group_friend))
        Tray {
            TrayRow(
                stringResource(R.string.key_holder),
                detail = leaving ?: holder ?: stringResource(R.string.no_holder),
                icon = Ph.Key,
                onClick = onFriends,
                trailing = { Chevron() },
            )
            TrayDivider()
            TrayRow(stringResource(R.string.privacy), detail = stringResource(R.string.privacy_help), icon = Ph.Eye, onClick = onPrivacy, trailing = { Chevron() })
        }
        SectionLabel(stringResource(R.string.group_studying))
        Tray {
            TrayRow(
                stringResource(R.string.my_goal),
                detail = exam.ifEmpty { stringResource(R.string.goal_row_help) },
                icon = Ph.Target,
                onClick = onGoal,
                trailing = { Chevron() },
            )
        }
    }
}
