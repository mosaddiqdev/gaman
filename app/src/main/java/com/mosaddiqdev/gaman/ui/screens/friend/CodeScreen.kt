package com.mosaddiqdev.gaman.ui.screens.friend

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.ui.components.*
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import com.mosaddiqdev.gaman.ui.theme.Tone

/** Screens 17, 17b and 17c: type the six digit code the key holder reads out. */
@Composable
fun CodeScreen(
    title: String,
    holder: String,
    help: String,
    action: String,
    error: String?,
    busy: Boolean,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit,
    other: String? = null,
    onOther: () -> Unit = {},
) {
    var code by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Page(
        bar = { TopBar(title, onBack) },
        footer = {
            KeyButton(action, { onSubmit(code) }, enabled = code.length == 6 && !busy)
            if (other != null) KeyButton(other, onOther, look = KeyLook.Dim, enabled = !busy)
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(Ph.Password, size = 72)
            Text(stringResource(R.string.type_code, holder), style = StudioType.title, color = Studio.palette.text, textAlign = TextAlign.Center)
            Text(help, style = StudioType.body, color = Studio.palette.muted, textAlign = TextAlign.Center)
        }
        CodeBoxes(code, { code = it }, tone = if (error != null) Tone.Stop else Tone.Neutral, focus = focus)
        if (error != null) {
            Tray(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                TrayRow(error, icon = Ph.WarningCircle, tone = Tone.Stop)
            }
        }
    }
}
