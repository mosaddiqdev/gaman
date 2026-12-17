package com.mosaddiqdev.studylock.ui

import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Plan
import com.mosaddiqdev.studylock.core.Schedule
import com.mosaddiqdev.studylock.core.Timing
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Locale

/** "7:00 PM", following the phone's 12 or 24 hour setting. */
fun clockTime(context: Context, minutes: Int): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, minutes / 60)
        set(Calendar.MINUTE, minutes % 60)
    }
    return DateFormat.getTimeFormat(context).format(calendar.time)
}

@Composable
private fun describe(timing: Timing): String {
    val context = LocalContext.current
    if (timing is Timing.Length) return duration(timing.minutes * 60_000L)
    val range = timing as Timing.Range
    val days = when {
        range.date != null -> stringResource(R.string.once)
        range.days.size == 7 -> stringResource(R.string.daily)
        else -> range.days.sorted().joinToString { DayOfWeek.of(it).getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
    }
    return stringResource(R.string.range_summary, clockTime(context, range.from), clockTime(context, range.to), days)
}

@Composable
fun SessionsScreen(
    plans: List<Plan>,
    selected: String?,
    onQuick: () -> Unit,
    onOpen: (Plan) -> Unit,
    onUse: (Plan) -> Unit,
    onNew: () -> Unit,
) {
    Page(actions = { KeyButton(stringResource(R.string.new_session), onNew) }) {
        Title(stringResource(R.string.sessions), stringResource(R.string.sessions_explanation))
        ListRow(
            stringResource(R.string.quick_session),
            Modifier.clickable(onClick = onQuick),
            detail = stringResource(R.string.quick_help),
        ) { if (selected == null) CheckMark(true) }
        plans.forEach { plan ->
            val isLength = plan.timing is Timing.Length
            // A timed one opens for editing. A length one is picked for Home.
            ListRow(
                plan.name,
                Modifier.clickable { if (isLength) onUse(plan) else onOpen(plan) },
                detail = describe(plan.timing),
            ) {
                if (isLength) {
                    if (selected == plan.id) CheckMark(true)
                    TextButton(onClick = { onOpen(plan) }) { Text(stringResource(R.string.edit)) }
                }
            }
        }
    }
}

/** [draft] is held by the caller, so it survives the trip to choose apps. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditSessionScreen(
    draft: Plan,
    others: List<Plan>,
    isNew: Boolean,
    appNames: String,
    onChange: (Plan) -> Unit,
    onApps: () -> Unit,
    onSave: (Plan) -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val timing = draft.timing
    val range = timing as? Timing.Range

    val now = LocalDateTime.now()
    // A one-off keeps a date from the moment it is saved.
    val result = if (range?.date != null) {
        range.copy(date = Schedule.oneOffDate(range.from, range.to, now))
    } else {
        timing
    }
    val clash = (result as? Timing.Range)?.let { mine ->
        others.firstOrNull { other ->
            val theirs = other.timing as? Timing.Range
            theirs != null && Schedule.overlaps(mine, theirs)
        }
    }
    val problem = when {
        range == null -> null
        range.length == 0 -> stringResource(R.string.same_time)
        range.date == null && range.days.isEmpty() -> stringResource(R.string.pick_a_day)
        clash != null -> stringResource(R.string.overlaps, clash.name)
        else -> null
    }
    val fallbackName = stringResource(R.string.default_session_name)

    Page(
        actions = {
            if (problem != null) Text(problem, style = MaterialTheme.typography.bodyMedium)
            KeyButton(
                // Saving a range that covers this moment locks straight away, so say so.
                stringResource(
                    if (Schedule.active(listOf(draft.copy(timing = result)), now) != null) {
                        R.string.save_and_lock
                    } else {
                        R.string.save_session
                    },
                ),
                { onSave(draft.copy(name = draft.name.trim().ifEmpty { fallbackName }, timing = result)) },
                enabled = problem == null,
            )
        },
    ) {
        NameHeading(draft.name, stringResource(if (isNew) R.string.name_session else R.string.session_name)) {
            onChange(draft.copy(name = it.take(30)))
        }

        Label(stringResource(R.string.apps_allowed))
        ListRow(
            appNames.ifEmpty { stringResource(R.string.none_chosen) },
            Modifier.clickable(onClick = onApps),
        ) {
            Text(
                stringResource(R.string.edit),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Label(stringResource(R.string.timing))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(stringResource(R.string.how_long), range == null, {
                if (range != null) onChange(draft.copy(timing = Timing.Length(45)))
            })
            Chip(stringResource(R.string.time_range), range != null, {
                if (range == null) {
                    val from = (LocalTime.now().hour + 1) % 24 * 60
                    onChange(draft.copy(timing = Timing.Range(from, (from + 60) % (24 * 60), date = 0)))
                }
            })
        }

        if (timing is Timing.Length) {
            Text(
                stringResource(R.string.minutes, timing.minutes),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(top = 24.dp, bottom = 12.dp),
            )
            DurationRuler(
                minutes = timing.minutes,
                description = stringResource(R.string.minutes, timing.minutes),
                onChange = { onChange(draft.copy(timing = Timing.Length(it))) },
            )
        }

        if (range != null) {
            fun pick(current: Int, set: (Int) -> Unit) = TimePickerDialog(
                context,
                { _, hour, minute -> set(hour * 60 + minute) },
                current / 60, current % 60, DateFormat.is24HourFormat(context),
            ).show()

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 12.dp)) {
                TimeWell(stringResource(R.string.from), clockTime(context, range.from), Modifier.weight(1f)) {
                    pick(range.from) { onChange(draft.copy(timing = range.copy(from = it))) }
                }
                TimeWell(stringResource(R.string.to), clockTime(context, range.to), Modifier.weight(1f)) {
                    pick(range.to) { onChange(draft.copy(timing = range.copy(to = it))) }
                }
            }

            Label(stringResource(R.string.repeat))
            val once = range.date != null
            val daily = !once && range.days.size == 7
            val choosing = !once && !daily
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(stringResource(R.string.once), once, {
                    onChange(draft.copy(timing = range.copy(days = emptySet(), date = 0)))
                })
                Chip(stringResource(R.string.daily), daily, {
                    onChange(draft.copy(timing = range.copy(days = (1..7).toSet(), date = null)))
                })
                Chip(stringResource(R.string.chosen_days), choosing, {
                    if (!choosing) onChange(draft.copy(timing = range.copy(days = emptySet(), date = null)))
                })
            }
            if (choosing) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    DayOfWeek.entries.forEach { day ->
                        val name = day.getDisplayName(TextStyle.FULL, Locale.getDefault())
                        val on = day.value in range.days
                        Chip(
                            day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            on,
                            {
                                val days = if (on) range.days - day.value else range.days + day.value
                                onChange(draft.copy(timing = range.copy(days = days)))
                            },
                            Modifier.semantics { contentDescription = name },
                            role = Role.Checkbox,
                            padding = 15.dp,
                        )
                    }
                }
            }
        }

        if (!isNew) {
            TextButton(onClick = onDelete, modifier = Modifier.padding(top = 24.dp)) {
                Text(stringResource(R.string.delete_session), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The session's name, typed where a title would be. */
@Composable
private fun NameHeading(name: String, placeholder: String, onChange: (String) -> Unit) {
    val style = MaterialTheme.typography.headlineLarge
    BasicTextField(
        value = name,
        onValueChange = onChange,
        singleLine = true,
        textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
        decorationBox = { field ->
            if (name.isEmpty()) Text(placeholder, style = style, color = MaterialTheme.colorScheme.outline)
            field()
        },
    )
}

@Composable
internal fun TimeWell(label: String, time: String, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.well().clickable(onClick = onClick).fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(time, style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp, lineHeight = 34.sp), maxLines = 1)
    }
}
