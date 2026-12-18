package com.mosaddiqdev.studylock.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Plan
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.data.AppInfo
import com.mosaddiqdev.studylock.data.Profile
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import com.mosaddiqdev.studylock.ui.theme.Tone

/** What Home shows about today. [week] is the last seven days in minutes, today last. */
data class Progress(val studiedToday: Long, val week: List<Long>, val daysWithoutPass: Int, val daysToExam: Long?) {
    val any get() = week.any { it > 0 }
}

/** Screens 4 and 4b. */
@Composable
fun HomeScreen(
    lengthPlans: List<Plan>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onSessions: () -> Unit,
    minutes: Int,
    onMinutes: (Int) -> Unit,
    endsAt: String,
    nextText: String?,
    apps: List<AppInfo>,
    onApps: () -> Unit,
    holder: String?,
    onKeyHolder: () -> Unit,
    ready: Boolean,
    onPermissions: () -> Unit,
    profile: Profile,
    progress: Progress,
    onSettings: () -> Unit,
    onLock: () -> Unit,
) {
    Page(
        bar = {
            TopBar(stringResource(R.string.app_name), null) {
                SoftButton(Ph.GearSix, stringResource(R.string.settings), onSettings)
            }
        },
        footer = {
            if (ready) {
                KeyButton(stringResource(R.string.lock_for, minutes), onLock, icon = Ph.LockSimpleFill)
            } else {
                KeyButton(stringResource(R.string.set_up), onPermissions)
            }
        },
    ) {
        Segmented(
            options = listOf(stringResource(R.string.quick)) + lengthPlans.map { it.name },
            selected = selected,
            onSelect = onSelect,
            scrolls = true,
            trailing = {
                Box(
                    Modifier.size(44.dp).clickable(role = Role.Button, onClickLabel = stringResource(R.string.sessions), onClick = onSessions),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(Ph.CalendarBlank.res), stringResource(R.string.sessions), tint = Studio.palette.muted, modifier = Modifier.size(22.dp))
                }
            },
        )
        if (nextText != null) {
            Text(nextText, style = StudioType.detail, color = Studio.palette.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        Tray {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(minutes.toString(), style = StudioType.figures(84f), color = Studio.palette.text)
                    Text(stringResource(R.string.min), style = StudioType.body, color = Studio.palette.muted, modifier = Modifier.padding(bottom = 14.dp))
                }
                DurationRuler(minutes, stringResource(R.string.minutes, minutes), onMinutes)
                Text(stringResource(R.string.ends_at, endsAt), style = StudioType.detail, color = Studio.palette.muted)
            }
        }
        Tray {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.stays_open), style = StudioType.row, color = Studio.palette.text)
                AppStrip(apps, onApps)
            }
            TrayDivider(inset = false)
            if (holder != null) {
                TrayRow(stringResource(R.string.holder_row, holder), icon = Ph.Key, onClick = onKeyHolder, trailing = { Chevron() })
            } else {
                TrayRow(
                    stringResource(R.string.no_holder),
                    detail = stringResource(R.string.no_holder_help),
                    icon = Ph.Key,
                    onClick = onKeyHolder,
                    trailing = { Pill(stringResource(R.string.share)) },
                )
            }
        }
        if (!ready) {
            Tray {
                TrayRow(
                    stringResource(R.string.permissions_needed),
                    detail = stringResource(R.string.lock_cant_start),
                    icon = Ph.ShieldWarning,
                    tone = Tone.Wait,
                    onClick = onPermissions,
                    trailing = { Chevron() },
                )
            }
        }
        if (progress.any) {
            Tray {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.studied_today, studyTime(androidx.compose.ui.platform.LocalContext.current, progress.studiedToday)),
                            style = StudioType.row,
                            color = Studio.palette.text,
                            modifier = Modifier.weight(1f),
                        )
                        if (progress.daysToExam != null) {
                            Text(
                                pluralStringResource(R.plurals.days_to_exam, progress.daysToExam.toInt(), profile.exam.ifBlank { stringResource(R.string.exam_fallback) }, progress.daysToExam.toInt()),
                                style = StudioType.detail,
                                color = Studio.palette.muted,
                            )
                        }
                    }
                    WeekBars(progress.week, Modifier.fillMaxWidth())
                    if (progress.daysWithoutPass > 0) {
                        Text(
                            pluralStringResource(R.plurals.days_without_pass, progress.daysWithoutPass, progress.daysWithoutPass),
                            style = StudioType.detail,
                            color = Studio.palette.muted,
                        )
                    }
                }
            }
        }
    }
}
