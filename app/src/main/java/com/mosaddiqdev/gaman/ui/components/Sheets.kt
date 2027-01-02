package com.mosaddiqdev.gaman.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** The bottom sheet every picker uses. The content is a separate composable so it can be photographed alone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Studio.palette.sheet,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        // The same margins as a screen, so titles line up with the page behind.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

/** The sheet's look without the sheet's behaviour, for pictures. */
@Composable
fun SheetBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Studio.palette.sheet)
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(width = 40.dp, height = 4.dp).clip(CircleShape).background(Studio.palette.faint))
        content()
    }
}

@Composable
fun SheetTitle(text: String) {
    Text(
        text,
        style = StudioType.sheetTitle,
        color = Studio.palette.text,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
    )
}

private const val PAD = 2

/** One column of values that snaps to the middle row. */
@Composable
private fun Wheel(name: String, count: Int, selected: Int, label: (Int) -> String, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val row = 48.dp
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected.coerceIn(0, count - 1))
    val fling = rememberSnapFlingBehavior(state)
    val latest by rememberUpdatedState(onSelect)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    // One tick each time a value passes the middle.
    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex }.drop(1).collect { haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex to state.isScrollInProgress }.collect { (index, moving) ->
            if (!moving && index in 0 until count) latest(index)
        }
    }
    // A screen reader meets one adjustable value, not a long list of numbers.
    val spoken = Modifier.clearAndSetSemantics {
        contentDescription = name
        stateDescription = label(selected)
        progressBarRangeInfo = ProgressBarRangeInfo(selected.toFloat(), 0f..(count - 1).toFloat(), (count - 2).coerceAtLeast(0))
        setProgress { target ->
            // Settling on the new row reports it, the same as after a swipe.
            scope.launch { state.scrollToItem(target.roundToInt().coerceIn(0, count - 1)) }
            true
        }
    }
    LazyColumn(state = state, flingBehavior = fling, modifier = modifier.height(row * 5).then(spoken), horizontalAlignment = Alignment.CenterHorizontally) {
        // Blank rows above and below let the first and last value reach the middle.
        items(count + PAD * 2) { slot ->
            val value = slot - PAD
            Box(Modifier.height(row).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (value in 0 until count) {
                    Text(
                        label(value),
                        style = StudioType.figures(26f),
                        color = if (value == selected) Studio.palette.text else Studio.palette.faint,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Hours, minutes in fives, and AM or PM when the phone uses a 12 hour clock. [minutes] is minutes after midnight. */
@Composable
fun TimeWheel(minutes: Int, onChange: (Int) -> Unit, is24: Boolean = DateFormat.is24HourFormat(LocalContext.current)) {
    val hour = minutes / 60
    val fives = (minutes % 60) / 5
    val pm = hour >= 12
    val shownHour = if (is24) hour else (hour % 12).let { if (it == 0) 12 else it }

    fun emit(newHour24: Int, newFives: Int) = onChange(newHour24 * 60 + newFives * 5)

    val hourName = stringResource(R.string.hour)
    val minuteName = stringResource(R.string.minute)
    val halfName = stringResource(R.string.am_pm)

    Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(Studio.palette.tile))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (is24) {
                Wheel(hourName, 24, hour, { "%02d".format(it) }, { emit(it, fives) }, Modifier.weight(1f))
            } else {
                // Values 1 to 12 sit at positions 0 to 11.
                Wheel(hourName, 12, shownHour - 1, { (it + 1).toString() }, { picked ->
                    val twelve = picked + 1
                    emit((twelve % 12) + if (pm) 12 else 0, fives)
                }, Modifier.weight(1f))
            }
            Text(":", style = StudioType.figures(26f), color = Studio.palette.muted)
            Wheel(minuteName, 12, fives, { "%02d".format(it * 5) }, { emit(hour, it) }, Modifier.weight(1f))
            if (!is24) {
                Wheel(halfName, 2, if (pm) 1 else 0, { if (it == 0) "AM" else "PM" }, { which ->
                    emit((hour % 12) + if (which == 1) 12 else 0, fives)
                }, Modifier.weight(1f))
            }
        }
    }
}

/** Screen 5c, the inside of the time sheet. */
@Composable
fun TimeSheetContent(title: String, minutes: Int, onChange: (Int) -> Unit, onDone: () -> Unit) {
    SheetTitle(title)
    TimeWheel(minutes, onChange)
    KeyButton(stringResource(R.string.done), onDone)
    Spacer(Modifier.height(8.dp))
}

/** Screen 19d, the inside of the exam date sheet. Past days can't be picked. */
@Composable
fun DateSheetContent(
    title: String,
    selected: LocalDate?,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDone: () -> Unit,
) {
    var month by remember { mutableStateOf(YearMonth.from(selected ?: today)) }
    val week = WeekFields.of(Locale.getDefault())
    val first = week.firstDayOfWeek
    SheetTitle(title)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + month.year,
            style = StudioType.row,
            color = Studio.palette.text,
            modifier = Modifier.weight(1f),
        )
        SoftButton(Ph.CaretLeftBold, stringResource(R.string.previous_month), { month = month.minusMonths(1) })
        Spacer(Modifier.width(8.dp))
        SoftButton(Ph.CaretRightBold, stringResource(R.string.next_month), { month = month.plusMonths(1) })
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                Text(
                    first.plus(i.toLong()).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = StudioType.detail,
                    color = Studio.palette.faint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val lead = (month.atDay(1).dayOfWeek.value - first.value + 7) % 7
        val cells = lead + month.lengthOfMonth()
        // Always six rows, so the sheet doesn't change height from month to month.
        for (rowIndex in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val day = rowIndex * 7 + col - lead + 1
                    Box(Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.Center) {
                        if (day in 1..month.lengthOfMonth()) {
                            val date = month.atDay(day)
                            val on = date == selected
                            val past = date.isBefore(today)
                            val spoken = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .then(if (on) Modifier.background(Color(0xFFEFEEEB)) else Modifier)
                                    .then(if (past) Modifier else Modifier.tap { onPick(date) })
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = spoken
                                        this.selected = on
                                        if (past) disabled()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    day.toString(),
                                    modifier = Modifier.clearAndSetSemantics {},
                                    style = StudioType.figures(16f, androidx.compose.ui.text.font.FontWeight.SemiBold),
                                    color = when {
                                        on -> Color(0xFF121213)
                                        past -> Studio.palette.faint.copy(alpha = 0.5f)
                                        else -> Studio.palette.text
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    KeyButton(stringResource(R.string.done), onDone, enabled = selected != null)
    Spacer(Modifier.height(8.dp))
}
