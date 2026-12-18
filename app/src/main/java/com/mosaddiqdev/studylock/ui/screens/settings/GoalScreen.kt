package com.mosaddiqdev.studylock.ui.screens.settings

import android.text.format.DateUtils
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.data.Profile
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import java.time.LocalDate
import java.time.ZoneId

/** Screens 19c and 19d: the exam and the reason shown on Home and when you try to leave. */
@Composable
fun GoalScreen(initial: Profile, onBack: () -> Unit, onSave: (Profile) -> Unit) {
    val context = LocalContext.current
    var exam by rememberSaveable { mutableStateOf(initial.exam) }
    var examDay by rememberSaveable { mutableStateOf(initial.examDay) }
    var reason by rememberSaveable { mutableStateOf(initial.reason) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val chosen = examDay?.let(LocalDate::ofEpochDay)

    Page(
        bar = { TopBar(stringResource(R.string.my_goal), onBack) },
        footer = { KeyButton(stringResource(R.string.save), { onSave(Profile(exam.trim(), examDay, reason.trim())) }) },
    ) {
        Heading(stringResource(R.string.goal_title), help = stringResource(R.string.goal_help))
        WellField(exam, { exam = it.take(30) }, stringResource(R.string.exam_name), icon = Ph.Target)
        PickWell(
            stringResource(R.string.exam_date),
            chosen?.let {
                DateUtils.formatDateTime(context, it.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR)
            } ?: stringResource(R.string.pick_exam_date),
            { picking = true },
            Modifier.fillMaxWidth(),
        )
        SectionLabel(stringResource(R.string.reason))
        WellField(reason, { reason = it.take(120) }, stringResource(R.string.reason_help), singleLine = false, minHeight = 120)
    }
    if (picking) {
        Sheet(onDismiss = { picking = false }) {
            DateSheetContent(
                title = stringResource(R.string.exam_date),
                selected = chosen,
                today = LocalDate.now(),
                onPick = { examDay = it.toEpochDay() },
                onDone = { picking = false },
            )
        }
    }
}
