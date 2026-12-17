package com.mosaddiqdev.studylock.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.data.Profile
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    Page(actions = { KeyButton(stringResource(R.string.get_started), onStart) }) {
        Box(
            Modifier
                .padding(top = 24.dp)
                .size(72.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(20.dp)),
        ) {
            Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, Modifier.fillMaxSize())
        }
        Spacer(Modifier.weight(1f).heightIn(min = 32.dp))
        Text(
            stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 52.sp, lineHeight = 54.sp),
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.welcome_help),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
        )
    }
}

@Composable
fun UsernameScreen(
    initial: String,
    busy: Boolean = false,
    error: String? = null,
    /** Offered when the name could not be claimed, so setup is never stuck. */
    onSkip: ((String) -> Unit)? = null,
    onClaim: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    val valid = Rules.isValidName(name)

    Page(
        actions = {
            if (error != null) Text(error, style = MaterialTheme.typography.bodyMedium)
            KeyButton(stringResource(R.string.claim), { onClaim(name) }, enabled = valid && !busy)
            if (error != null && onSkip != null) {
                KeyButton(stringResource(R.string.skip_for_now), { onSkip(name) }, enabled = valid, secondary = true)
            }
        },
    ) {
        Title(stringResource(R.string.name_title), stringResource(R.string.name_help))
        Field(
            name,
            { typed -> name = typed.lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(20) },
            stringResource(R.string.name_placeholder),
            Modifier.padding(top = 12.dp).heightIn(min = 64.dp),
            textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 22.sp, fontWeight = FontWeight.Medium),
        )
        Text(
            stringResource(R.string.name_rule),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/** Optional. Also used to edit the same details later. */
@Composable
fun GoalScreen(initial: Profile, onSave: (Profile) -> Unit) {
    val context = LocalContext.current
    var exam by rememberSaveable { mutableStateOf(initial.exam) }
    var examDay by rememberSaveable { mutableStateOf(initial.examDay) }
    var reason by rememberSaveable { mutableStateOf(initial.reason) }

    Page(
        actions = {
            KeyButton(stringResource(R.string.save), { onSave(Profile(exam.trim(), examDay, reason.trim())) })
            KeyButton(stringResource(R.string.skip), { onSave(initial) }, secondary = true)
        },
    ) {
        Title(stringResource(R.string.goal_title), stringResource(R.string.goal_help))
        Field(exam, { exam = it.take(30) }, stringResource(R.string.exam_name))
        val chosen = examDay?.let(LocalDate::ofEpochDay)
        TextButton(
            onClick = {
                val start = chosen ?: LocalDate.now()
                DatePickerDialog(
                    context,
                    { _, year, month, day -> examDay = LocalDate.of(year, month + 1, day).toEpochDay() },
                    start.year, start.monthValue - 1, start.dayOfMonth,
                ).show()
            },
        ) {
            Text(
                chosen?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
                    ?: stringResource(R.string.pick_exam_date),
            )
        }
        Field(reason, { reason = it.take(80) }, stringResource(R.string.reason), singleLine = false)
        Label(stringResource(R.string.reason_help))
    }
}
