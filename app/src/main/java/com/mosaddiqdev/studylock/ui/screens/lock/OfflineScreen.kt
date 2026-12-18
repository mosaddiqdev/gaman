package com.mosaddiqdev.studylock.ui.screens.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType

/** Screen 7. With [onLock] it comes before a session; without, it is a guide to read. */
@Composable
fun OfflineScreen(onBack: () -> Unit, onLock: (() -> Unit)?, onSkip: () -> Unit) {
    Page(
        bar = { TopBar(stringResource(R.string.go_offline), onBack) },
        footer = {
            if (onLock != null) {
                KeyButton(stringResource(R.string.offline_done), onLock)
                KeyButton(stringResource(R.string.offline_skip), onSkip, look = KeyLook.Dim)
            } else {
                KeyButton(stringResource(R.string.done), onSkip)
            }
        },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(Ph.WifiSlash, size = 72)
            Text(stringResource(R.string.offline_title), style = StudioType.title, color = Studio.palette.text, textAlign = TextAlign.Center)
            Text(stringResource(R.string.offline_help), style = StudioType.body, color = Studio.palette.muted, textAlign = TextAlign.Center)
        }
        Tray {
            listOf(
                R.string.offline_1 to R.string.offline_1_help,
                R.string.offline_2 to R.string.offline_2_help,
                R.string.offline_3 to R.string.offline_3_help,
            ).forEachIndexed { index, (title, help) ->
                if (index > 0) TrayDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Studio.palette.tile), contentAlignment = Alignment.Center) {
                        Text((index + 1).toString(), style = StudioType.row, color = Studio.palette.text)
                    }
                    Column {
                        Text(stringResource(title), style = StudioType.row, color = Studio.palette.text)
                        Text(stringResource(help), style = StudioType.detail, color = Studio.palette.muted)
                    }
                }
            }
        }
        Text(
            stringResource(R.string.offline_after),
            style = StudioType.detail,
            color = Studio.palette.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
