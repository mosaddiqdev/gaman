package com.mosaddiqdev.studylock.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Plan
import com.mosaddiqdev.studylock.core.Timing
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** Screen 4c. Timed sessions lock by themselves; length ones are started from Home. */
@Composable
fun SessionsScreen(
    plans: List<Plan>,
    nextId: String?,
    onBack: () -> Unit,
    onOpen: (Plan) -> Unit,
    onNew: () -> Unit,
) {
    val context = LocalContext.current
    val timed = plans.filter { it.timing is Timing.Range }
    val lengths = plans.filter { it.timing is Timing.Length }
    Page(
        bar = { TopBar(stringResource(R.string.sessions), onBack) },
        footer = { KeyButton(stringResource(R.string.new_session), onNew) },
    ) {
        if (plans.isEmpty()) {
            Spacer(Modifier.weight(1f))
            EmptyState(Ph.CalendarBlank, stringResource(R.string.sessions_empty_title), stringResource(R.string.sessions_empty))
            Spacer(Modifier.weight(1f))
        }
        if (timed.isNotEmpty()) {
            SectionLabel(stringResource(R.string.lock_by_themselves))
            timed.forEach { plan ->
                val range = plan.timing as Timing.Range
                Tray(Modifier.clip(TrayShape).tap { onOpen(plan) }) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(plan.name, style = StudioType.detail, color = Studio.palette.muted, modifier = Modifier.weight(1f))
                            if (plan.id == nextId) Pill(stringResource(R.string.next_badge))
                        }
                        Text(
                            clockTime(context, range.from) + " – " + clockTime(context, range.to),
                            style = StudioType.figures(30f),
                            color = Studio.palette.text,
                        )
                        if (range.date != null) {
                            Text(stringResource(R.string.once), style = StudioType.detail, color = Studio.palette.muted)
                        } else {
                            DayDots(range.days)
                        }
                    }
                }
            }
        }
        if (lengths.isNotEmpty()) {
            SectionLabel(stringResource(R.string.you_start_them))
            Tray {
                lengths.forEachIndexed { index, plan ->
                    if (index > 0) TrayDivider()
                    TrayRow(plan.name, detail = context.describe(plan.timing), icon = Ph.Play, onClick = { onOpen(plan) }, trailing = { Chevron() })
                }
            }
        }
    }
}

/** Seven letters, lit on the days it runs. */
@Composable
fun DayDots(days: Set<Int>) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        DayOfWeek.entries.forEach { day ->
            val on = day.value in days
            Box(
                Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(if (on) androidx.compose.ui.graphics.Color(0xFFEFEEEB) else Studio.palette.tile),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = StudioType.detail.copy(fontSize = StudioType.sp(11f)),
                    color = if (on) androidx.compose.ui.graphics.Color(0xFF121213) else Studio.palette.faint,
                )
            }
        }
    }
}
