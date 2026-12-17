package com.mosaddiqdev.studylock.ui

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.data.Profile
import java.util.Date

data class Progress(val studiedToday: Long, val daysWithoutPass: Int, val daysToExam: Long?)

@Composable
fun HomeScreen(
    profile: Profile,
    progress: Progress,
    allowedNames: String,
    emergencyNames: String,
    ready: Boolean,
    onGoal: () -> Unit,
    onApps: () -> Unit,
    onEmergency: () -> Unit,
    onPermissions: () -> Unit,
    onLock: (minutes: Int) -> Unit,
) {
    var minutes by rememberSaveable { mutableIntStateOf(45) }
    val context = LocalContext.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val ends = DateFormat.getTimeFormat(context).format(Date(System.currentTimeMillis() + minutes * 60_000L))

    Page(
        actions = {
            KeyButton(
                text = if (ready) stringResource(R.string.lock_for, minutes) else stringResource(R.string.set_up),
                onClick = { if (ready) onLock(minutes) else onPermissions() },
            )
        },
    ) {
        val days = progress.daysToExam
        Title(
            if (days == null) {
                stringResource(R.string.home_title)
            } else {
                val exam = profile.exam.ifEmpty { stringResource(R.string.exam_fallback) }
                pluralStringResource(R.plurals.days_to_exam, days.toInt(), exam, days.toInt())
            },
            profile.reason.ifEmpty { null },
        )
        Text(stringResource(R.string.studied_today, duration(progress.studiedToday)), color = muted)
        if (progress.daysWithoutPass > 0) {
            Text(
                pluralStringResource(R.plurals.days_without_pass, progress.daysWithoutPass, progress.daysWithoutPass),
                color = muted,
            )
        }

        Row(Modifier.padding(top = 40.dp)) {
            Text("$minutes", style = MaterialTheme.typography.displayLarge, modifier = Modifier.alignByBaseline())
            Text(stringResource(R.string.min), color = muted, modifier = Modifier.alignByBaseline().padding(start = 8.dp))
        }
        DurationRuler(
            minutes = minutes,
            description = stringResource(R.string.minutes, minutes),
            onChange = { minutes = it },
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(stringResource(R.string.ends_at, ends), color = muted, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))

        ListRow(
            stringResource(R.string.open_apps),
            Modifier.clickable(onClick = onApps),
            detail = allowedNames.ifEmpty { stringResource(R.string.none_chosen) },
        )
        ListRow(
            stringResource(R.string.emergency_apps),
            Modifier.clickable(onClick = onEmergency),
            detail = emergencyNames.ifEmpty { stringResource(R.string.emergency_none, Rules.PASSES_PER_DAY) },
        )
        ListRow(
            stringResource(R.string.my_goal),
            Modifier.clickable(onClick = onGoal),
            detail = profile.exam.ifEmpty { stringResource(R.string.goal_row_help) },
        )
        ListRow(stringResource(R.string.permissions_row), Modifier.clickable(onClick = onPermissions))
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
