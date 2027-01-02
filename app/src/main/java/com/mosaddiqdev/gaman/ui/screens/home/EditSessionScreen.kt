package com.mosaddiqdev.gaman.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.core.Occurrence
import com.mosaddiqdev.gaman.core.Plan
import com.mosaddiqdev.gaman.core.Schedule
import com.mosaddiqdev.gaman.core.Timing
import com.mosaddiqdev.gaman.ui.components.*
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import com.mosaddiqdev.gaman.ui.theme.Tone
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** Screens 5 and 5b. [draft] is held by the caller, so it survives the trip to choose apps. */
@Composable
fun EditSessionScreen(
    draft: Plan,
    others: List<Plan>,
    isNew: Boolean,
    /** Whether saving a run that is due now would lock: it needs a key holder, among other things. */
    locksNow: (Occurrence) -> Boolean,
    appNames: String,
    onChange: (Plan) -> Unit,
    onApps: () -> Unit,
    onBack: () -> Unit,
    onSave: (Plan) -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val timing = draft.timing
    val range = timing as? Timing.Range
    var picking by rememberSaveable { mutableStateOf<String?>(null) }

    val now = LocalDateTime.now()
    // A one-off keeps a date from the moment it is saved.
    val result = if (range?.date != null) range.copy(date = Schedule.oneOffDate(range.from, range.to, now)) else timing
    val clash = (result as? Timing.Range)?.let { mine ->
        others.firstOrNull { other ->
            val theirs = other.timing as? Timing.Range
            theirs != null && Schedule.overlaps(mine, theirs)
        }
    }
    val problem = when {
        range == null -> null
        range.from == range.to -> stringResource(R.string.same_time)
        range.date == null && range.days.isEmpty() -> stringResource(R.string.pick_a_day)
        clash != null -> stringResource(R.string.overlaps, clash.name)
        else -> null
    }
    val fallbackName = stringResource(R.string.default_session_name)

    Page(
        bar = {
            TopBar(stringResource(if (isNew) R.string.new_session else R.string.edit_session), onBack) {
                if (!isNew) SoftButton(Ph.Trash, stringResource(R.string.delete_session), onDelete)
            }
        },
        footer = {
            if (problem != null) {
                Tray { TrayRow(problem, icon = Ph.WarningCircle, tone = Tone.Stop) }
            }
            KeyButton(
                stringResource(if (Schedule.active(listOf(draft.copy(timing = result)), now)?.let(locksNow) == true) R.string.save_and_lock else R.string.save_session),
                { onSave(draft.copy(name = draft.name.trim().ifEmpty { fallbackName }, timing = result)) },
                enabled = problem == null,
            )
        },
    ) {
        WellField(draft.name, { onChange(draft.copy(name = it.take(30))) }, stringResource(R.string.name_session), icon = Ph.PencilSimple)
        Tray {
            TrayRow(
                stringResource(R.string.apps_allowed),
                detail = appNames.ifEmpty { stringResource(R.string.none_chosen) },
                icon = Ph.SquaresFour,
                onClick = onApps,
                trailing = { Chevron() },
            )
        }
        SectionLabel(stringResource(R.string.timing))
        Segmented(
            listOf(stringResource(R.string.how_long), stringResource(R.string.time_range)),
            if (range == null) 0 else 1,
            { which ->
                if (which == 0 && range != null) onChange(draft.copy(timing = Timing.Length(60)))
                if (which == 1 && range == null) {
                    val from = (LocalTime.now().hour + 1) % 24 * 60
                    onChange(draft.copy(timing = Timing.Range(from, (from + 60) % (24 * 60), date = 0)))
                }
            },
        )
        if (timing is Timing.Length) {
            Tray {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(timing.minutes.toString(), style = StudioType.figures(84f), color = Studio.palette.text)
                        Text(stringResource(R.string.min), style = StudioType.body, color = Studio.palette.muted, modifier = Modifier.padding(bottom = 14.dp))
                    }
                    DurationRuler(timing.minutes, stringResource(R.string.minutes, timing.minutes), { onChange(draft.copy(timing = Timing.Length(it))) })
                    Text(stringResource(R.string.you_start_from_home), style = StudioType.detail, color = Studio.palette.muted)
                }
            }
        }
        if (range != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PickWell(stringResource(R.string.from), clockTime(context, range.from), { picking = "from" }, Modifier.weight(1f))
                PickWell(stringResource(R.string.to), clockTime(context, range.to), { picking = "to" }, Modifier.weight(1f))
            }
            SectionLabel(stringResource(R.string.repeat))
            val once = range.date != null
            val daily = !once && range.days.size == 7
            val choosing = !once && !daily
            Segmented(
                listOf(stringResource(R.string.once), stringResource(R.string.daily), stringResource(R.string.chosen_days)),
                when { once -> 0; daily -> 1; else -> 2 },
                { which ->
                    when (which) {
                        0 -> onChange(draft.copy(timing = range.copy(days = emptySet(), date = 0)))
                        1 -> onChange(draft.copy(timing = range.copy(days = (1..7).toSet(), date = null)))
                        else -> if (!choosing) onChange(draft.copy(timing = range.copy(days = emptySet(), date = null)))
                    }
                },
            )
            if (choosing) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DayOfWeek.entries.forEach { day ->
                        val on = day.value in range.days
                        Chip(
                            day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            on,
                            {
                                val days = if (on) range.days - day.value else range.days + day.value
                                onChange(draft.copy(timing = range.copy(days = days)))
                            },
                            Modifier.weight(1f).semantics { contentDescription = day.getDisplayName(TextStyle.FULL, Locale.getDefault()) },
                            role = Role.Checkbox,
                            sides = 0.dp,
                        )
                    }
                }
            }
        }
    }

    if (range != null && picking != null) {
        val isFrom = picking == "from"
        Sheet(onDismiss = { picking = null }) {
            var value by remember { mutableIntStateOf(if (isFrom) range.from else range.to) }
            TimeSheetContent(
                title = stringResource(if (isFrom) R.string.start_time else R.string.end_time),
                minutes = value,
                onChange = { value = it },
                onDone = {
                    onChange(draft.copy(timing = if (isFrom) range.copy(from = value) else range.copy(to = value)))
                    picking = null
                },
            )
        }
    }
}
