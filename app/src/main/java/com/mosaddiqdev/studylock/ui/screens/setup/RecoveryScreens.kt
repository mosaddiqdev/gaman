package com.mosaddiqdev.studylock.ui.screens.setup

import androidx.compose.foundation.layout.*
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

/** Shown once after a name is claimed, and again from Settings. */
@Composable
fun RecoveryScreen(code: String, onShare: () -> Unit, onDone: () -> Unit, onBack: (() -> Unit)?) {
    Page(
        bar = { TopBar(stringResource(R.string.recovery_row), onBack) },
        footer = {
            KeyButton(stringResource(R.string.recovery_share), onShare, look = KeyLook.Dim, icon = Ph.PaperPlaneTilt)
            KeyButton(stringResource(R.string.recovery_done), onDone)
        },
    ) {
        Heading(stringResource(R.string.recovery_title), help = stringResource(R.string.recovery_help))
        Tray {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    code,
                    style = StudioType.figures(26f, androidx.compose.ui.text.font.FontWeight.SemiBold),
                    color = Studio.palette.text,
                    textAlign = TextAlign.Center,
                )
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
