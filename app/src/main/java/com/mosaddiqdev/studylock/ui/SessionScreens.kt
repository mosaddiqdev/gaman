package com.mosaddiqdev.studylock.ui

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.data.AppInfo
import com.mosaddiqdev.studylock.data.SessionState
import com.mosaddiqdev.studylock.data.Summary
import java.util.Date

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
    val context = LocalContext.current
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
        Text(
            session.name.ifEmpty { stringResource(R.string.quick_session) },
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(clock(session.remaining), style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(top = 80.dp))
        Text(
            stringResource(R.string.ends_at, DateFormat.getTimeFormat(context).format(Date(session.endsAt))),
            color = muted,
            modifier = Modifier.padding(bottom = 32.dp),
        )
        if (session.passApp != null) {
            Text(stringResource(R.string.pass_open, clock(session.passRemaining)), Modifier.padding(bottom = 12.dp))
        }
        apps.forEach { app ->
            ListRow(
                app.label,
                Modifier.clickable { onOpen(app) },
                detail = stringResource(R.string.open),
                icon = app.icon,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
        Text(
            clock(Rules.PASS_LENGTH),
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.padding(top = 80.dp),
        )
        Title(stringResource(R.string.pass_title), pluralStringResource(R.plurals.passes_left, passesLeft, passesLeft))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            apps.forEach { option ->
                Chip(option.label, option.packageName == selected, { selected = option.packageName })
            }
        }
    }
}

@Composable
fun DoneScreen(summary: Summary?, studiedToday: Long, onHome: () -> Unit) {
    val context = LocalContext.current
    val format = DateFormat.getTimeFormat(context)

    Page(actions = { KeyButton(stringResource(R.string.back_home), onHome) }) {
        Text(
            clock(summary?.studied ?: 0),
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.padding(top = 120.dp),
        )
        Title(stringResource(R.string.done_title))
        if (summary != null) {
            val passes = if (summary.passes == 0) {
                stringResource(R.string.no_passes)
            } else {
                pluralStringResource(R.plurals.passes_used, summary.passes, summary.passes)
            }
            Text(
                stringResource(
                    R.string.done_summary,
                    summary.name.ifEmpty { stringResource(R.string.quick_session) },
                    format.format(Date(summary.start)),
                    format.format(Date(summary.end)),
                    passes,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            stringResource(R.string.studied_today, duration(studiedToday)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun clock(millis: Long) = DateUtils.formatElapsedTime((millis + 999) / 1000)
