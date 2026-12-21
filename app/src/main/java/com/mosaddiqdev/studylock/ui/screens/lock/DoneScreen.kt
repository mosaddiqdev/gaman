package com.mosaddiqdev.studylock.ui.screens.lock

import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.data.Profile
import com.mosaddiqdev.studylock.data.Summary
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.screens.home.Progress
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import com.mosaddiqdev.studylock.ui.theme.Tone
import java.util.Date

/** Screen 10. */
@Composable
fun DoneScreen(summary: Summary?, profile: Profile, progress: Progress, onHome: () -> Unit) {
    val context = LocalContext.current
    val format = DateFormat.getTimeFormat(context)
    // The tick pops in with a little overshoot, and the phone taps once.
    val pop = remember { Animatable(0.6f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 320f))
    }
    Page(footer = { KeyButton(stringResource(R.string.back_home), onHome) }) {
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            IconTile(Ph.CheckBold, Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }, tone = Tone.Ok, size = 80)
            Text(
                stringResource(R.string.done_title),
                style = StudioType.title,
                color = Studio.palette.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (summary != null) {
            Tray {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigNumber(Rules.hoursAndMinutes(summary.studied))
                    Text(
                        stringResource(
                            R.string.done_summary_short,
                            summary.name.ifEmpty { stringResource(R.string.quick_session) },
                            format.format(Date(summary.start)),
                            format.format(Date(summary.end)),
                        ),
                        style = StudioType.detail,
                        color = Studio.palette.muted,
                        textAlign = TextAlign.Center,
                    )
                    if (summary.passes == 0) {
                        Pill(stringResource(R.string.no_passes_used), tone = Tone.Ok, icon = Ph.CheckCircle)
                    } else {
                        Pill(pluralStringResource(R.plurals.passes_used, summary.passes, summary.passes), tone = Tone.Wait)
                    }
                }
            }
        }
        if (progress.any) {
            Tray {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.studied_today, studyTime(androidx.compose.ui.platform.LocalContext.current, progress.studiedToday)), style = StudioType.row, color = Studio.palette.text)
                    WeekBars(progress.week, Modifier.fillMaxWidth())
                }
            }
        }
        Spacer(Modifier.weight(1f))
    }
}
