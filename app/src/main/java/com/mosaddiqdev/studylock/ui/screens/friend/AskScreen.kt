package com.mosaddiqdev.studylock.ui.screens.friend

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Tone

/** Screen 16: what to open, for how long, and why. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskScreen(
    holder: String,
    draft: AskDraft,
    lastBlocked: Pair<String, String>?,
    chosenNames: String,
    busy: Boolean,
    error: String?,
    onChange: (AskDraft) -> Unit,
    onChooseApps: () -> Unit,
    onRelease: () -> Unit,
    onSend: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    val onlyLast = lastBlocked != null && !draft.everything && draft.apps == listOf(lastBlocked.first)
    val custom = !draft.everything && draft.apps.isNotEmpty() && !onlyLast

    Page(
        bar = { TopBar(stringResource(R.string.ask_name, holder), onBack) },
        footer = {
            if (error != null) Tray { TrayRow(error, icon = Ph.WarningCircle, tone = Tone.Stop) }
            KeyButton(stringResource(R.string.send_request), onSend, enabled = draft.ready && !busy)
        },
    ) {
        SectionLabel(stringResource(R.string.ask_what))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (lastBlocked != null) {
                Chip(lastBlocked.second, onlyLast, { onChange(draft.copy(apps = arrayListOf(lastBlocked.first), everything = false)) })
            }
            Chip(if (custom) chosenNames else stringResource(R.string.choose_apps), custom, onChooseApps)
            Chip(stringResource(R.string.everything), draft.everything, { onChange(draft.copy(everything = true, apps = ArrayList())) })
        }
        SectionLabel(stringResource(R.string.ask_how_long))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 15, 30).forEach { minutes ->
                Chip(
                    stringResource(R.string.n_min, minutes),
                    draft.time == AskDraft.PRESET && draft.preset == minutes,
                    { onChange(draft.copy(time = AskDraft.PRESET, preset = minutes)) },
                )
            }
            Chip(stringResource(R.string.type_it), draft.time == AskDraft.TYPED, { onChange(draft.copy(time = AskDraft.TYPED)) })
            Chip(stringResource(R.string.time_range), draft.time == AskDraft.RANGE, { onChange(draft.copy(time = AskDraft.RANGE)) })
        }
        if (draft.time == AskDraft.TYPED) {
            WellField(
                draft.typed,
                { onChange(draft.copy(typed = it.filter(Char::isDigit).take(3))) },
                stringResource(R.string.type_minutes),
                icon = Ph.Clock,
                keyboard = KeyboardType.Number,
            )
        }
        if (draft.time == AskDraft.RANGE) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PickWell(stringResource(R.string.from), clockTime(context, draft.from), { picking = "from" }, Modifier.weight(1f))
                PickWell(stringResource(R.string.to), clockTime(context, draft.to), { picking = "to" }, Modifier.weight(1f))
            }
        }
        SectionLabel(stringResource(R.string.ask_why))
        WellField(
            draft.reason,
            { onChange(draft.copy(reason = it.take(200))) },
            stringResource(R.string.ask_why_help),
            singleLine = false,
            minHeight = 120,
        )
        Spacer(Modifier.weight(1f))
        Tray {
            TrayRow(
                stringResource(R.string.no_reply, holder),
                detail = stringResource(R.string.start_release),
                icon = Ph.Hourglass,
                onClick = onRelease,
                trailing = { Chevron() },
            )
        }
    }

    if (picking != null) {
        val isFrom = picking == "from"
        Sheet(onDismiss = { picking = null }) {
            var value by remember { mutableIntStateOf(if (isFrom) draft.from else draft.to) }
            TimeSheetContent(
                title = stringResource(if (isFrom) R.string.start_time else R.string.end_time),
                minutes = value,
                onChange = { value = it },
                onDone = {
                    onChange(if (isFrom) draft.copy(from = value) else draft.copy(to = value))
                    picking = null
                },
            )
        }
    }
}
