package com.mosaddiqdev.studylock.ui.screens.setup

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import com.mosaddiqdev.studylock.ui.theme.Tone

/**
 * Screens 2 and 2b. Only a name, no email or password. [error] is shown as a red row;
 * [onSkip], when given, lets someone carry on without claiming the name.
 */
@Composable
fun UsernameScreen(
    initial: String,
    busy: Boolean,
    error: String?,
    onBack: (() -> Unit)?,
    onClaim: (String) -> Unit,
    onSkip: (() -> Unit)? = null,
    onOwn: ((String) -> Unit)? = null,
    action: String = stringResource(R.string.claim),
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    val valid = Rules.isValidName(name)
    Page(
        bar = { TopBar(stringResource(R.string.your_name), onBack) },
        footer = {
            KeyButton(action, { onClaim(name) }, enabled = valid && !busy)
            if (error != null && onOwn != null) KeyButton(stringResource(R.string.own_name), { onOwn(name) }, look = KeyLook.Dim)
            if (error != null && onSkip != null) KeyButton(stringResource(R.string.skip_for_now), { onSkip() }, look = KeyLook.Dim)
        },
    ) {
        Heading(stringResource(R.string.name_title), help = stringResource(R.string.name_help))
        Spacer(Modifier.height(4.dp))
        WellField(
            value = name,
            onChange = { typed -> name = typed.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(20) },
            placeholder = stringResource(R.string.name_placeholder),
            icon = Ph.At,
            tone = if (error != null) Tone.Stop else Tone.Neutral,
        )
        if (error != null) {
            Tray {
                TrayRow(error, icon = Ph.WarningCircle, tone = Tone.Stop)
            }
        } else {
            Text(
                stringResource(R.string.name_rule),
                style = StudioType.detail,
                color = Studio.palette.muted,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}
