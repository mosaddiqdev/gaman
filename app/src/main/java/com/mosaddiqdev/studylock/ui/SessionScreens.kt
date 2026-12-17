package com.mosaddiqdev.studylock.ui

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.sp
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
    holder: String?,
    waiting: Boolean,
    declined: Boolean,
    onAsk: () -> Unit,
    onCode: () -> Unit,
    onTell: () -> Unit,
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
            if (holder != null) {
                // With a key holder, leaving early goes through them.
                when {
                    wait == null && waiting -> {
                        Text(stringResource(R.string.waiting_for, holder), color = muted)
                        KeyButton(stringResource(R.string.tell, holder), onTell)
                    }
                    wait == null -> KeyButton(stringResource(R.string.ask_unlock), onAsk)
                    wait > 0 -> {
                        Text(stringResource(R.string.end_in, Rules.clock(wait)), color = muted)
                        KeyButton(stringResource(R.string.keep_studying), onKeepGoing)
                    }
                    else -> {
                        KeyButton(stringResource(R.string.keep_studying), onKeepGoing)
                        KeyButton(stringResource(R.string.end_now), onEnd, secondary = true)
                    }
                }
                KeyButton(stringResource(R.string.enter_code, holder), onCode, secondary = true)
            } else when {
                wait == null -> TextButton(onClick = onAskToEnd) { Text(stringResource(R.string.end_early), color = muted) }
                wait > 0 -> {
                    Text(stringResource(R.string.end_in, Rules.clock(wait)), color = muted)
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
        Spacer(Modifier.weight(1f).heightIn(min = 32.dp))
        BigNumber(Rules.clock(session.remaining))
        Text(
            stringResource(R.string.ends_at, DateFormat.getTimeFormat(context).format(Date(session.endsAt))),
            color = muted,
            modifier = Modifier.padding(bottom = 32.dp),
        )
        if (declined && holder != null) {
            Text(stringResource(R.string.said_no, holder), Modifier.padding(bottom = 12.dp))
        }
        if (session.grantRemaining > 0) {
            val what = if (session.grantAll) R.string.all_open else R.string.granted_open
            Text(stringResource(what, Rules.clock(session.grantRemaining)), Modifier.padding(bottom = 12.dp))
        }
        if (session.passApp != null) {
            Text(stringResource(R.string.pass_open, Rules.clock(session.passRemaining)), Modifier.padding(bottom = 12.dp))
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
        actions = {
            KeyButton(stringResource(R.string.open_for_five), { app?.let { onUse(it, reason) } }, enabled = app != null && passesLeft > 0)
            KeyButton(stringResource(R.string.cancel), onCancel, secondary = true)
        },
    ) {
        Spacer(Modifier.weight(1f).heightIn(min = 16.dp))
        BigNumber(Rules.clock(Rules.PASS_LENGTH))
        val left = pluralStringResource(R.plurals.passes_left, passesLeft, passesLeft)
        Title(
            stringResource(R.string.pass_title),
            if (holder == null) left else stringResource(R.string.pass_seen, left, holder),
        )
        Spacer(Modifier.weight(1f).heightIn(min = 16.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            apps.forEach { option ->
                Chip(option.label, option.packageName == selected, { selected = option.packageName })
            }
        }
        if (holder != null) {
            Field(
                reason,
                { reason = it.take(80) },
                stringResource(R.string.pass_reason),
                Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
fun DoneScreen(summary: Summary?, onHome: () -> Unit) {
    val context = LocalContext.current
    val format = DateFormat.getTimeFormat(context)

    Page(actions = { KeyButton(stringResource(R.string.back_home), onHome) }) {
        Spacer(Modifier.weight(1f))
        BigNumber(Rules.hoursAndMinutes(summary?.studied ?: 0))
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
        Spacer(Modifier.weight(1f))
    }
}

/** A countdown always on one line: smaller once it has hours in it. */
@Composable
private fun BigNumber(text: String) {
    val size = if (text.length > 5) 72.sp else 96.sp
    Text(
        text,
        style = MaterialTheme.typography.displayLarge.copy(fontSize = size, lineHeight = 104.sp),
        maxLines = 1,
        softWrap = false,
    )
}
