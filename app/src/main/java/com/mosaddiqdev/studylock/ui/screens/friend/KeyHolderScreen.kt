package com.mosaddiqdev.studylock.ui.screens.friend

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** Screens 11 and 11b. [leaving] says when the holder goes, if removal was asked for. */
@Composable
fun KeyHolderScreen(
    holder: String?,
    leaving: String?,
    busy: Boolean,
    error: String?,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onRemove: () -> Unit,
) {
    Page(
        bar = { TopBar(stringResource(R.string.key_holder), onBack) },
        footer = {
            if (error != null) Tray { TrayRow(error, icon = Ph.WarningCircle, tone = Tone.Stop) }
            if (holder == null) {
                KeyButton(stringResource(R.string.share_link), onShare, enabled = !busy)
            } else {
                Tray {
                    TrayRow(
                        stringResource(R.string.remove_holder),
                        detail = leaving ?: stringResource(R.string.remove_help, holder),
                        icon = Ph.UserMinus,
                        tone = Tone.Stop,
                        onClick = onRemove,
                        trailing = { Chevron() },
                    )
                }
            }
        },
    ) {
        if (holder == null) {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile(Ph.Key, size = 72)
                Text(stringResource(R.string.no_holder_title), style = StudioType.title, color = Studio.palette.text, textAlign = TextAlign.Center)
                Text(stringResource(R.string.share_help), style = StudioType.body, color = Studio.palette.muted, textAlign = TextAlign.Center)
            }
            SectionLabel(stringResource(R.string.they_can))
        } else {
            Tray {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Avatar(holder, 80)
                    Spacer(Modifier.height(8.dp))
                    Text(holder, style = StudioType.bar, color = Studio.palette.text)
                    Text(stringResource(R.string.holds_your_key), style = StudioType.detail, color = Studio.palette.muted)
                }
            }
            SectionLabel(stringResource(R.string.holder_can, holder))
        }
        Tray {
            TrayRow(stringResource(R.string.can_1), detail = stringResource(R.string.can_1_help), icon = Ph.Eye)
            TrayDivider()
            TrayRow(stringResource(R.string.can_2), detail = stringResource(R.string.can_2_help), icon = Ph.Password)
            TrayDivider()
            TrayRow(stringResource(R.string.can_3), icon = Ph.CheckCircle)
        }
        Spacer(Modifier.weight(1f))
    }
}
