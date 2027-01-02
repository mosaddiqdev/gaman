package com.mosaddiqdev.gaman.ui.screens.lock

import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.core.Rules
import com.mosaddiqdev.gaman.data.AppInfo
import com.mosaddiqdev.gaman.data.SessionState
import com.mosaddiqdev.gaman.ui.components.*
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import com.mosaddiqdev.gaman.ui.theme.Tone
import java.util.Date

/** Screens 8, 8b and 8c. What is offered to leave depends on the key holder and the wait. */
@Composable
fun LockedScreen(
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
    val wait = session.endEarlyWait
    val fraction = if (session.length > 0) session.remaining.toFloat() / session.length else 0f
    // When the lock has only just started, the ruler fills tick by tick and the phone gives one firm tap.
    val fresh = remember { session.length - session.remaining < 8_000 }
    val fill = remember { Animatable(if (fresh) 0f else 1f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        if (fresh) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            fill.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
    }

    Page(
        bar = {
            TopBar(session.name.ifEmpty { stringResource(R.string.quick_session) }, null) {
                Pill(stringResource(R.string.locked), icon = Ph.LockSimpleFill)
            }
        },
        footer = {
            when {
                holder != null && wait == null && waiting -> {
                    KeyButton(stringResource(R.string.tell, holder), onTell)
                }
                holder != null && wait == null -> KeyButton(stringResource(R.string.ask_unlock_name, holder), onAsk)
                wait == null -> KeyButton(stringResource(R.string.end_early), onAskToEnd, look = KeyLook.Dim)
                wait > 0 -> KeyButton(stringResource(R.string.keep_studying), onKeepGoing)
                else -> {
                    KeyButton(stringResource(R.string.keep_studying), onKeepGoing)
                    KeyButton(stringResource(R.string.end_now), onEnd, look = KeyLook.Dim)
                }
            }
        },
    ) {
        Tray {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BigNumber(Rules.clock(session.remaining))
                Text(
                    stringResource(R.string.ends_at, DateFormat.getTimeFormat(context).format(Date(session.endsAt))),
                    style = StudioType.detail,
                    color = Studio.palette.muted,
                )
                Spacer(Modifier.height(12.dp))
                DrainRuler(fraction * fill.value)
            }
        }
        if (declined && holder != null) {
            Tray { TrayRow(stringResource(R.string.said_no, holder), icon = Ph.XCircle, tone = Tone.Stop) }
        }
        if (session.grantRemaining > 0) {
            Tray {
                TrayRow(
                    stringResource(if (session.grantAll) R.string.all_open else R.string.granted_open, Rules.clock(session.grantRemaining)),
                    icon = Ph.LockSimpleOpen,
                    tone = Tone.Ok,
                )
            }
        }
        if (session.passApp != null) {
            Tray { TrayRow(stringResource(R.string.pass_open, Rules.clock(session.passRemaining)), icon = Ph.FirstAid, tone = Tone.Wait) }
        }
        if (apps.isNotEmpty()) {
            SectionLabel(stringResource(R.string.open_these))
            Tray { AppGrid(apps, onOpen) }
        }
        Spacer(Modifier.weight(1f))
        Tray {
            var any = false
            if (holder != null && wait == null && waiting) {
                any = true
                // Still the way to ask again, or to start the release when no answer comes.
                TrayRow(stringResource(R.string.waiting_for, holder), icon = Ph.PaperPlaneTilt, tone = Tone.Wait, onClick = onAsk, trailing = { Chevron() })
            }
            if (canPass) {
                if (any) TrayDivider()
                any = true
                TrayRow(
                    stringResource(R.string.emergency_pass),
                    detail = pluralStringResource(R.plurals.pass_left_short, passesLeft, passesLeft),
                    icon = Ph.FirstAid,
                    onClick = if (passesLeft > 0) onPass else null,
                    trailing = { Chevron() },
                )
            }
            if (holder != null) {
                if (any) TrayDivider()
                any = true
                TrayRow(stringResource(R.string.enter_code, holder), icon = Ph.Password, onClick = onCode, trailing = { Chevron() })
            }
            if (wait != null) {
                if (any) TrayDivider()
                any = true
                if (wait > 0) {
                    TrayRow(
                        stringResource(R.string.end_in, Rules.clock(wait)),
                        detail = stringResource(if (holder == null) R.string.short_wait else R.string.wait_running),
                        icon = Ph.Hourglass,
                        tone = Tone.Wait,
                    )
                } else {
                    TrayRow(stringResource(R.string.wait_over), detail = stringResource(R.string.wait_over_help), icon = Ph.CheckCircle, tone = Tone.Ok)
                }
            }
            if (!any) TrayRow(stringResource(R.string.nothing_else), icon = Ph.LockSimple)
        }
    }
}
