package com.mosaddiqdev.studylock.ui

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.data.Profile
import java.util.Date

data class Progress(val studiedToday: Long, val daysWithoutPass: Int, val daysToExam: Long?)

@Composable
fun HomeScreen(
    sessionName: String,
    minutes: Int,
    onMinutes: (Int) -> Unit,
    profile: Profile,
    progress: Progress,
    allowedCount: Int,
    allowedNames: String,
    nextScheduled: String?,
    ready: Boolean,
    holder: String?,
    onFriends: () -> Unit,
    onSessions: () -> Unit,
    onApps: () -> Unit,
    onSettings: () -> Unit,
    onPermissions: () -> Unit,
    onLock: () -> Unit,
) {
    val context = LocalContext.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val small = MaterialTheme.typography.bodyMedium
    val ends = DateFormat.getTimeFormat(context).format(Date(System.currentTimeMillis() + minutes * 60_000L))

    Page(
        actions = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListRow(
                    if (allowedCount == 0) {
                        stringResource(R.string.none_chosen)
                    } else {
                        pluralStringResource(R.plurals.apps_stay_open, allowedCount, allowedCount)
                    },
                    Modifier.clickable(onClick = onApps),
                    detail = allowedNames.ifEmpty { null },
                ) { Text(stringResource(R.string.edit), style = small, color = muted) }
                ListRow(
                    if (holder == null) stringResource(R.string.no_holder) else stringResource(R.string.holder_row, holder),
                    Modifier.clickable(onClick = onFriends),
                    detail = if (holder == null) stringResource(R.string.no_holder_help) else null,
                ) { if (holder == null) Text(stringResource(R.string.share), style = small, color = muted) }
            }
            KeyButton(
                text = if (ready) stringResource(R.string.lock_for, minutes) else stringResource(R.string.set_up),
                onClick = if (ready) onLock else onPermissions,
            )
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(sessionName, style = small, color = muted, modifier = Modifier.weight(1f).semantics { heading() })
            TextButton(onClick = onSessions) { Text(stringResource(R.string.change), color = muted) }
            TextButton(onClick = onSettings) { Text(stringResource(R.string.settings), color = muted) }
        }

        // Only what is real: what is coming, their exam and reason, and what they have done.
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (nextScheduled != null) Text(nextScheduled, style = small)
            val days = progress.daysToExam
            if (days != null) {
                val exam = profile.exam.ifEmpty { stringResource(R.string.exam_fallback) }
                Text(pluralStringResource(R.plurals.days_to_exam, days.toInt(), exam, days.toInt()), style = small)
            }
            if (profile.reason.isNotEmpty()) Text(profile.reason, style = small, color = muted)
            if (progress.studiedToday >= 60_000) {
                Text(stringResource(R.string.studied_today, duration(progress.studiedToday)), style = small, color = muted)
            }
            if (progress.daysWithoutPass > 0) {
                Text(
                    pluralStringResource(R.plurals.days_without_pass, progress.daysWithoutPass, progress.daysWithoutPass),
                    style = small,
                    color = muted,
                )
            }
        }

        Spacer(Modifier.height(64.dp))
        Row {
            Text("$minutes", style = MaterialTheme.typography.displayLarge.copy(fontSize = 104.sp, lineHeight = 112.sp), modifier = Modifier.alignByBaseline())
            Text(stringResource(R.string.min), color = muted, modifier = Modifier.alignByBaseline().padding(start = 10.dp))
        }
        DurationRuler(
            minutes = minutes,
            description = stringResource(R.string.minutes, minutes),
            onChange = onMinutes,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(stringResource(R.string.ends_at_slide, ends), style = small, color = muted, modifier = Modifier.padding(top = 12.dp))
        Spacer(Modifier.weight(1f).heightIn(min = 24.dp))
    }
}

@Composable
fun duration(millis: Long): String {
    val minutes = (millis / 60_000).toInt()
    return if (minutes < 60) {
        stringResource(R.string.minutes, minutes)
    } else if (minutes % 60 == 0) {
        stringResource(R.string.hours, minutes / 60)
    } else {
        stringResource(R.string.hours_minutes, minutes / 60, minutes % 60)
    }
}
