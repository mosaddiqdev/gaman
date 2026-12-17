package com.mosaddiqdev.studylock.ui

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mosaddiqdev.studylock.R
import java.io.Serializable
import java.time.LocalTime

/** Screen 11. [leaving] says when the holder goes, if removal was asked for. */
@Composable
fun FriendsScreen(holder: String?, leaving: String?, busy: Boolean, error: String?, onShare: () -> Unit, onDone: () -> Unit) {
    Page(
        actions = {
            if (error != null) Text(error, style = MaterialTheme.typography.bodyMedium)
            if (holder == null) {
                KeyButton(stringResource(R.string.share_link), onShare, enabled = !busy)
            }
            KeyButton(stringResource(R.string.done), onDone, secondary = true)
        },
    ) {
        Title(stringResource(R.string.friends))
        if (holder == null) {
            Text(stringResource(R.string.share_help), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            ListRow(holder, detail = leaving ?: stringResource(R.string.holds_your_key))
        }
    }
}

/** What is being asked for. Serializable, so it survives rotation and a trip to choose apps. */
data class AskDraft(
    val apps: ArrayList<String>,
    val from: Int,
    val to: Int,
    val everything: Boolean = false,
    val time: Int = PRESET,
    val preset: Int = 15,
    val typed: String = "",
    val reason: String = "",
) : Serializable {
    val minutes get() = when (time) {
        TYPED -> typed.toIntOrNull() ?: 0
        RANGE -> (to - from + 24 * 60) % (24 * 60)
        else -> preset
    }

    val ready get() = (everything || apps.isNotEmpty()) && minutes in 1..720 && reason.isNotBlank()

    companion object {
        const val PRESET = 0
        const val TYPED = 1
        const val RANGE = 2

        fun start(lastBlocked: String?): AskDraft {
            val hour = (LocalTime.now().hour + 1) % 24 * 60
            return AskDraft(ArrayList(listOfNotNull(lastBlocked)), hour, (hour + 30) % (24 * 60))
        }
    }
}

/** Screen 16. */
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
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val small = MaterialTheme.typography.bodyMedium
    val onlyLast = lastBlocked != null && !draft.everything && draft.apps == listOf(lastBlocked.first)

    Page(
        actions = {
            if (error != null) Text(error, style = small)
            KeyButton(stringResource(R.string.send_request), onSend, enabled = draft.ready && !busy)
            KeyButton(stringResource(R.string.cancel), onCancel, secondary = true)
        },
    ) {
        Title(stringResource(R.string.ask_name, holder))
        Label(stringResource(R.string.ask_what))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (lastBlocked != null) {
                Chip(lastBlocked.second, onlyLast, {
                    onChange(draft.copy(apps = arrayListOf(lastBlocked.first), everything = false))
                })
            }
            Chip(stringResource(R.string.choose_apps), !draft.everything && !onlyLast && draft.apps.isNotEmpty(), onChooseApps)
            Chip(stringResource(R.string.everything), draft.everything, { onChange(draft.copy(everything = true)) })
        }
        if (!draft.everything && !onlyLast && chosenNames.isNotEmpty()) {
            Text(chosenNames, style = small, color = muted, modifier = Modifier.padding(top = 8.dp))
        }

        Label(stringResource(R.string.ask_how_long))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 15, 30).forEach { minutes ->
                Chip(
                    stringResource(R.string.minutes, minutes),
                    draft.time == AskDraft.PRESET && draft.preset == minutes,
                    { onChange(draft.copy(time = AskDraft.PRESET, preset = minutes)) },
                )
            }
            Chip(stringResource(R.string.type_it), draft.time == AskDraft.TYPED, { onChange(draft.copy(time = AskDraft.TYPED)) })
            Chip(stringResource(R.string.time_range), draft.time == AskDraft.RANGE, { onChange(draft.copy(time = AskDraft.RANGE)) })
        }
        if (draft.time == AskDraft.TYPED) {
            Field(
                draft.typed,
                { typed -> onChange(draft.copy(typed = typed.filter(Char::isDigit).take(3))) },
                stringResource(R.string.type_minutes),
                Modifier.padding(top = 12.dp),
                keyboard = KeyboardType.Number,
            )
        }
        if (draft.time == AskDraft.RANGE) {
            fun pick(current: Int, set: (Int) -> Unit) = TimePickerDialog(
                context,
                { _, hour, minute -> set(hour * 60 + minute) },
                current / 60, current % 60, DateFormat.is24HourFormat(context),
            ).show()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 12.dp)) {
                TimeWell(stringResource(R.string.from), clockTime(context, draft.from), Modifier.weight(1f)) {
                    pick(draft.from) { onChange(draft.copy(from = it)) }
                }
                TimeWell(stringResource(R.string.to), clockTime(context, draft.to), Modifier.weight(1f)) {
                    pick(draft.to) { onChange(draft.copy(to = it)) }
                }
            }
        }

        Label(stringResource(R.string.ask_why))
        Field(
            draft.reason,
            { onChange(draft.copy(reason = it.take(200))) },
            stringResource(R.string.ask_why_help),
            Modifier.heightIn(min = 96.dp),
            singleLine = false,
        )
        TextButton(onClick = onRelease, modifier = Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.release, holder), color = muted)
        }
    }
}

/** Screen 17, also used wherever the key holder's say is needed. */
@Composable
fun CodeScreen(
    holder: String,
    help: String,
    action: String,
    error: String?,
    busy: Boolean,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
    other: String = stringResource(R.string.cancel),
    onOther: () -> Unit = onCancel,
) {
    var code by rememberSaveable { mutableStateOf("") }
    val label = stringResource(R.string.code_label)

    Page(
        actions = {
            if (error != null) Text(error, style = MaterialTheme.typography.bodyMedium)
            KeyButton(action, { onSubmit(code); code = "" }, enabled = code.length == 6 && !busy)
            KeyButton(other, onOther, secondary = true)
        },
    ) {
        Title(stringResource(R.string.type_code, holder), help)
        BasicTextField(
            value = code,
            onValueChange = { typed -> code = typed.filter(Char::isDigit).take(6) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 40.sp,
                letterSpacing = 0.14.em,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .well()
                .padding(vertical = 18.dp)
                .semantics { contentDescription = label },
            decorationBox = { field ->
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    if (code.isEmpty()) {
                        Text(
                            "••• •••",
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 40.sp),
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    field()
                }
            },
        )
        Spacer(Modifier.weight(1f))
    }
}
