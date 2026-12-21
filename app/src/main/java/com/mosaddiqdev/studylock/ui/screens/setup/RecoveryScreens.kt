package com.mosaddiqdev.studylock.ui.screens.setup

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.mosaddiqdev.studylock.ui.theme.color
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import com.mosaddiqdev.studylock.ui.theme.Tone

/**
 * Shown once after a name is claimed, and again from Settings. The code is copied as soon as it
 * appears, and tapping it copies it again. It stays on one line and scrolls sideways on narrow phones.
 */
@Composable
fun RecoveryScreen(code: String, onShare: () -> Unit, onDone: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(code) {
        if (code.isNotEmpty()) copied = context.copyText(code)
    }
    Page(
        bar = { TopBar(stringResource(R.string.recovery_row), onBack) },
        footer = {
            KeyButton(stringResource(R.string.recovery_share), onShare, look = KeyLook.Dim, icon = Ph.PaperPlaneTilt)
            KeyButton(stringResource(R.string.recovery_done), onDone)
        },
    ) {
        Heading(stringResource(R.string.recovery_title), help = stringResource(R.string.recovery_help))
        Tray(Modifier.clip(TrayShape)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .tap(onClickLabel = stringResource(R.string.recovery_copy)) { copied = context.copyText(code) }
                    .padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        code,
                        style = StudioType.figures(26f, FontWeight.SemiBold),
                        color = Studio.palette.text,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        painterResource((if (copied) Ph.CheckBold else Ph.Copy).res),
                        null,
                        tint = if (copied) Tone.Ok.color() else Studio.palette.muted,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        stringResource(if (copied) R.string.recovery_copied else R.string.recovery_copy),
                        style = StudioType.detail,
                        color = if (copied) Tone.Ok.color() else Studio.palette.muted,
                    )
                }
            }
        }
        Tray { TrayRow(stringResource(R.string.recovery_warn), icon = Ph.WarningCircle, tone = Tone.Wait) }
    }
}

/** Takes a taken name back with its recovery code, after a reinstall. */
@Composable
fun RecoverScreen(name: String, busy: Boolean, error: String?, onBack: () -> Unit, onSubmit: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    val clean = code.uppercase().filter { it.isLetterOrDigit() }
    Page(
        bar = { TopBar(stringResource(R.string.recover_title), onBack) },
        footer = { KeyButton(stringResource(R.string.recover_action), { onSubmit(clean) }, enabled = clean.length == 16 && !busy) },
    ) {
        Heading(stringResource(R.string.recover_title), help = stringResource(R.string.recover_help, name))
        WellField(
            code,
            { code = it.uppercase().filter { c -> c.isLetterOrDigit() || c == '-' }.take(19) },
            stringResource(R.string.recovery_placeholder),
            icon = Ph.Password,
            tone = if (error != null) Tone.Stop else Tone.Neutral,
        )
        if (error != null) Tray { TrayRow(error, icon = Ph.WarningCircle, tone = Tone.Stop) }
    }
}
