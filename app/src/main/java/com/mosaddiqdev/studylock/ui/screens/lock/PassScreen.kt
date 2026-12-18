package com.mosaddiqdev.studylock.ui.screens.lock

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.data.AppInfo
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType

/** Screen 18: one emergency app for five minutes, no approval. The reason is shown to the key holder. */
@Composable
fun PassScreen(
    apps: List<AppInfo>,
    passesLeft: Int,
    holder: String?,
    onUse: (AppInfo, String) -> Unit,
    onCancel: () -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val app = apps.firstOrNull { it.packageName == selected }
    Page(
        bar = { TopBar(stringResource(R.string.emergency_pass), onCancel) },
        footer = { KeyButton(stringResource(R.string.open_for_five), { app?.let { onUse(it, reason) } }, enabled = app != null && passesLeft > 0) },
    ) {
        Tray {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BigNumber(Rules.clock(Rules.PASS_LENGTH))
                val left = pluralStringResource(R.plurals.passes_left, passesLeft, passesLeft)
                Text(
                    if (holder == null) left else stringResource(R.string.pass_seen, left, holder),
                    style = StudioType.detail,
                    color = Studio.palette.muted,
                    textAlign = TextAlign.Center,
                )
            }
        }
        SectionLabel(stringResource(R.string.pick_one))
        Tray {
            apps.forEachIndexed { index, option ->
                if (index > 0) TrayDivider()
                TrayRow(
                    option.label,
                    appIcon = option.icon,
                    modifier = Modifier.selectable(option.packageName == selected, role = Role.RadioButton) { selected = option.packageName },
                    trailing = { CheckBox(option.packageName == selected) },
                )
            }
        }
        if (holder != null) {
            WellField(reason, { reason = it.take(80) }, stringResource(R.string.pass_reason), icon = Ph.ChatText)
        }
    }
}
