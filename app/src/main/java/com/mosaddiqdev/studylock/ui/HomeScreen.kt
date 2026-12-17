package com.mosaddiqdev.studylock.ui

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
            KeyButton(
                text = if (ready) stringResource(R.string.lock_for, minutes) else stringResource(R.string.set_up),
                onClick = if (ready) onLock else onPermissions,
            )
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Text(
                sessionName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            TextButton(onClick = onSettings) { Text(stringResource(R.string.settings), color = muted) }
        }

        // Only what is real: the exam, their own reason, and what they have done.
        val days = progress.daysToExam
        if (days != null) {
            val exam = profile.exam.ifEmpty { stringResource(R.string.exam_fallback) }
            Text(pluralStringResource(R.plurals.days_to_exam, days.toInt(), exam, days.toInt()), style = small)
        }
        if (profile.reason.isNotEmpty()) Text(profile.reason, style = small, color = muted)
        Text(stringResource(R.string.studied_today, duration(progress.studiedToday)), style = small, color = muted)
        if (progress.daysWithoutPass > 0) {
            Text(
                pluralStringResource(R.plurals.days_without_pass, progress.daysWithoutPass, progress.daysWithoutPass),
                style = small,
                color = muted,
            )
        }

        Row(Modifier.padding(top = 56.dp)) {
            Text("$minutes", style = MaterialTheme.typography.displayLarge, modifier = Modifier.alignByBaseline())
            Text(stringResource(R.string.min), color = muted, modifier = Modifier.alignByBaseline().padding(start = 8.dp))
        }
        DurationRuler(
            minutes = minutes,
            description = stringResource(R.string.minutes, minutes),
            onChange = onMinutes,
            modifier = Modifier.padding(top = 24.dp),
        )
        Text(
            stringResource(R.string.ends_at, ends),
            style = small,
            color = muted,
            modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
        )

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
            stringResource(R.string.sessions),
            Modifier.clickable(onClick = onSessions),
            detail = nextScheduled ?: stringResource(R.string.sessions_help),
        ) { Text(stringResource(R.string.change), style = small, color = muted) }
    }
}

@Composable
fun duration(millis: Long): String {
    val minutes = (millis / 60_000).toInt()
    return if (minutes < 60) {
        stringResource(R.string.minutes, minutes)
    } else {
        stringResource(R.string.hours_minutes, minutes / 60, minutes % 60)
    }
}
