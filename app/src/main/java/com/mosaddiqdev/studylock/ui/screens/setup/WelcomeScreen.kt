package com.mosaddiqdev.studylock.ui.screens.setup

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip

/** Screen 1. The sample countdown only shows what a locked phone looks like. */
@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    Page(footer = { KeyButton(stringResource(R.string.get_started), onStart) }) {
        Box(Modifier.padding(top = 8.dp).size(64.dp).clip(RoundedCornerShape(18.dp)).background(Studio.palette.tray), contentAlignment = Alignment.Center) {
            Icon(painterResource(Ph.KeyholeFill.res), null, tint = Studio.palette.text, modifier = Modifier.size(32.dp))
        }
        // A picture of the lock screen, not a live timer.
        Tray(Modifier.clearAndSetSemantics { }) {
            Column(Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("32:08", style = StudioType.figures(72f), color = Studio.palette.text)
                DrainRuler(0.62f)
                Text(stringResource(R.string.welcome_sample), style = StudioType.detail, color = Studio.palette.muted)
            }
        }
        Tray {
            TrayRow(stringResource(R.string.welcome_1), detail = stringResource(R.string.welcome_1_help), icon = Ph.LockSimple)
            TrayDivider()
            TrayRow(stringResource(R.string.welcome_2), detail = stringResource(R.string.welcome_2_help), icon = Ph.Key)
            TrayDivider()
            TrayRow(stringResource(R.string.welcome_3), detail = stringResource(R.string.welcome_3_help), icon = Ph.Clock)
        }
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(R.string.welcome_title),
            style = StudioType.hero.copy(fontSize = StudioType.sp(36f), lineHeight = StudioType.sp(39f)),
            color = Studio.palette.text,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp).semantics { heading() },
        )
    }
}
