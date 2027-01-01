package com.mosaddiqdev.gaman.ui.screens.home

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
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.core.Plan
import com.mosaddiqdev.gaman.core.Rules
import com.mosaddiqdev.gaman.data.AppInfo
import com.mosaddiqdev.gaman.data.Profile
import com.mosaddiqdev.gaman.ui.components.*
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import com.mosaddiqdev.gaman.ui.theme.Tone

/** What Home shows about today. [week] is the last seven days in minutes, today last. */
data class Progress(val studiedToday: Long, val week: List<Long>, val daysWithoutPass: Int, val daysToExam: Long?) {
    val any get() = week.any { it > 0 }
}

/** Screens 4, 4b, H1 and H4. [paused] is the scheduled sessions, which wait while no one holds the key. */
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
    lost: String?,
    paused: List<String>,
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
            if (holder == null) KeyButton(stringResource(R.string.choose_holder), onKeyHolder, look = KeyLook.Dim)
            when {
                !ready -> KeyButton(stringResource(R.string.set_up), onPermissions)
                holder == null -> KeyButton(stringResource(R.string.add_holder_first), onLock, enabled = false, icon = Ph.LockSimple)
                else -> KeyButton(stringResource(R.string.lock_for, minutes), onLock, icon = Ph.LockSimpleFill)
            }
        },
    ) {
        // Someone who had a holder needs to hear they are gone before anything else.
        if (holder == null && lost != null) {
            HolderNeeded(
                stringResource(R.string.holder_lost, lost),
                stringResource(R.string.holder_lost_help),
                stringResource(R.string.action),
                Ph.WarningCircle,
                onKeyHolder,
            )
            Paused(paused)
        }
        Segmented(
            options = listOf(stringResource(R.string.quick)) + lengthPlans.map { it.name },
            selected = selected,
            onSelect = onSelect,
            scrolls = true,
            trailing = {
                Box(
                    Modifier.size(44.dp).tap(onClickLabel = stringResource(R.string.sessions), onClick = onSessions),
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
        if (holder == null && lost == null) {
            HolderNeeded(
                stringResource(R.string.no_holder),
                stringResource(R.string.holder_needed_help),
                stringResource(R.string.needed),
                Ph.Key,
                onKeyHolder,
            )
            Paused(paused)
        }
        Tray {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.stays_open), style = StudioType.row, color = Studio.palette.text)
                AppStrip(apps, onApps)
            }
            if (holder != null) {
                TrayDivider(inset = false)
                TrayRow(stringResource(R.string.holder_row, holder), icon = Ph.Key, onClick = onKeyHolder, trailing = { Chevron() })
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

/** The amber row that says the lock is waiting for a key holder. */
@Composable
private fun HolderNeeded(title: String, help: String, badge: String, icon: Ph, onClick: () -> Unit) {
    Tray {
        TrayRow(title, detail = help, icon = icon, tone = Tone.Wait, onClick = onClick, trailing = { Pill(badge, tone = Tone.Wait) })
    }
}

@Composable
private fun Paused(names: List<String>) {
    if (names.isEmpty()) return
    val detail = if (names.size == 1) {
        stringResource(R.string.paused_one, names.first())
    } else {
        pluralStringResource(R.plurals.paused_more, names.size - 1, names.first(), names.size - 1)
    }
    Tray { TrayRow(stringResource(R.string.paused_title), detail = detail, icon = Ph.Clock) }
}
