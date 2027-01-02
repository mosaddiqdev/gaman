package com.mosaddiqdev.gaman.ui.screens.friend

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.ui.components.*
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import com.mosaddiqdev.gaman.ui.theme.Tone
import kotlinx.coroutines.delay

/** Screen H2: send the link and wait. [link] is null until the server has given one. */
@Composable
fun ChooseHolderScreen(
    link: String?,
    error: String?,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onRetry: () -> Unit,
) {
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }
    Page(
        bar = { TopBar(stringResource(R.string.key_holder), onBack) },
        footer = {
            if (error != null) Tray { TrayRow(error, icon = Ph.WarningCircle, tone = Tone.Stop) }
            if (link == null && error != null) {
                KeyButton(stringResource(R.string.try_again), onRetry)
            } else {
                KeyButton(stringResource(R.string.share_link), onShare, enabled = link != null, icon = Ph.PaperPlaneTilt)
                KeyButton(
                    stringResource(if (copied) R.string.recovery_copied else R.string.copy_link),
                    {
                        onCopy()
                        copied = true
                    },
                    look = KeyLook.Dim,
                    enabled = link != null,
                )
            }
        },
    ) {
        Column(Modifier.padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.send_link_title),
                style = StudioType.title,
                color = Studio.palette.text,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
            )
            Text(stringResource(R.string.send_link_help), style = StudioType.body, color = Studio.palette.muted)
            // Said before the link is sent, not after.
            Text(stringResource(R.string.holder_sees), style = StudioType.detail, color = Studio.palette.muted)
        }
        Row(
            Modifier.fillMaxWidth().well().heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(Ph.LinkSimple.res), null, tint = Studio.palette.muted, modifier = Modifier.size(20.dp))
            Text(
                link?.removePrefix("https://") ?: stringResource(R.string.getting_link),
                style = StudioType.chip,
                color = if (link == null) Studio.palette.muted else Studio.palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (link != null) {
            Tray {
                TrayRow(
                    stringResource(R.string.waiting_friend),
                    detail = stringResource(R.string.waiting_friend_help),
                    icon = Ph.Hourglass,
                    tone = Tone.Wait,
                )
            }
        }
    }
}

/** Screen H3: a friend has just accepted. */
@Composable
fun AcceptedScreen(holder: String, onStart: () -> Unit, onHome: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) { haptic.performHapticFeedback(HapticFeedbackType.Confirm) }
    Page(
        footer = {
            KeyButton(stringResource(R.string.start_studying), onStart)
            KeyButton(stringResource(R.string.back_home), onHome, look = KeyLook.Dim)
        },
    ) {
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box {
                Avatar(holder, 96)
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(6.dp, 6.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFF8FDDAA), Color(0xFF6BC38C))))
                        .border(3.dp, Studio.palette.background, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(Ph.CheckBold.res), null, tint = Color(0xFF0E2A18), modifier = Modifier.size(18.dp))
                }
            }
            Text(
                stringResource(R.string.accepted_title, holder),
                style = StudioType.title,
                color = Studio.palette.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.accepted_help), style = StudioType.body, color = Studio.palette.muted, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.weight(1f))
    }
}

/**
 * Screens H6 and H7: who holds the key. Changing it goes through removing them, which takes
 * their code or a day, and is closed while a session runs. [leaving] says when they go.
 */
@Composable
fun KeyHolderScreen(
    holder: String,
    leaving: String?,
    running: Boolean,
    onBack: () -> Unit,
    onChange: () -> Unit,
) {
    Page(bar = { TopBar(stringResource(R.string.key_holder), onBack) }) {
        Tray {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Avatar(holder, 84)
                Spacer(Modifier.height(8.dp))
                Text(holder, style = StudioType.bar, color = Studio.palette.text, textAlign = TextAlign.Center)
                Text(stringResource(R.string.holds_your_key), style = StudioType.detail, color = Studio.palette.muted)
            }
        }
        Tray(if (running) Modifier.alpha(0.55f) else Modifier) {
            TrayRow(
                stringResource(R.string.change_holder),
                detail = when {
                    running -> stringResource(R.string.change_holder_locked)
                    leaving != null -> leaving
                    else -> stringResource(R.string.change_holder_help)
                },
                icon = if (running) Ph.LockSimple else Ph.Key,
                onClick = if (running) null else onChange,
                trailing = {
                    if (running) Pill(stringResource(R.string.locked)) else Chevron()
                },
            )
        }
        Text(
            stringResource(if (running) R.string.same_holder_note else R.string.change_holder_note),
            style = StudioType.detail,
            color = Studio.palette.muted,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}
