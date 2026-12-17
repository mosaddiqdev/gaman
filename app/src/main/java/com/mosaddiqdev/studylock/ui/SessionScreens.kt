package com.mosaddiqdev.studylock.ui

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.data.AppInfo
import com.mosaddiqdev.studylock.data.SessionState

@Composable
fun RunningScreen(
    session: SessionState,
    apps: List<AppInfo>,
    passesLeft: Int,
    canPass: Boolean,
    onOpen: (AppInfo) -> Unit,
    onPass: () -> Unit,
    onAskToEnd: () -> Unit,
    onKeepGoing: () -> Unit,
    onEnd: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val wait = session.endEarlyWait

    Page(
        actions = {
            if (canPass) {
                KeyButton(
                    pluralStringResource(R.plurals.pass_button, passesLeft, passesLeft),
                    onPass,
                    secondary = true,
                    enabled = passesLeft > 0,
                )
            }
            when {
                wait == null -> TextButton(onClick = onAskToEnd) { Text(stringResource(R.string.end_early), color = muted) }
                wait > 0 -> {
                    Text(stringResource(R.string.end_in, clock(wait)), color = muted)
                    KeyButton(stringResource(R.string.keep_studying), onKeepGoing)
                }
                else -> {
                    KeyButton(stringResource(R.string.keep_studying), onKeepGoing)
                    KeyButton(stringResource(R.string.end_now), onEnd, secondary = true)
                }
            }
        },
    ) {
        Text(clock(session.remaining), style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(top = 64.dp))
        Text(stringResource(R.string.time_left), color = muted)
        DrainRuler(session.remaining.toFloat() / session.length, Modifier.padding(vertical = 24.dp))
        if (session.passApp != null) {
            Text(stringResource(R.string.pass_open, clock(session.passRemaining)), Modifier.padding(bottom = 12.dp))
        }
        apps.forEach { app ->
            ListRow(app.label, Modifier.clickable { onOpen(app) }, icon = app.icon)
        }
    }
}

@Composable
fun PassScreen(apps: List<AppInfo>, passesLeft: Int, onUse: (AppInfo) -> Unit, onCancel: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val app = apps.firstOrNull { it.packageName == selected }

    Page(
        actions = {
            KeyButton(stringResource(R.string.open_for_five), { app?.let(onUse) }, enabled = app != null && passesLeft > 0)
            KeyButton(stringResource(R.string.cancel), onCancel, secondary = true)
        },
    ) {
        Title(stringResource(R.string.pass_title), pluralStringResource(R.plurals.passes_left, passesLeft, passesLeft))
        apps.forEach { option ->
            val isSelected = option.packageName == selected
            ListRow(
                option.label,
                Modifier.selectable(isSelected, role = Role.RadioButton) { selected = option.packageName },
                icon = option.icon,
            ) { RadioButton(selected = isSelected, onClick = null) }
        }
    }
}

@Composable
fun DoneScreen(studiedToday: Long, onHome: () -> Unit) {
    Page(actions = { KeyButton(stringResource(R.string.back_home), onHome) }) {
        Title(stringResource(R.string.done_title), stringResource(R.string.studied_today, duration(studiedToday)))
    }
}

private fun clock(millis: Long) = DateUtils.formatElapsedTime((millis + 999) / 1000)
