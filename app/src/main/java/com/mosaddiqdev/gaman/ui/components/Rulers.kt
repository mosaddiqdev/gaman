package com.mosaddiqdev.gaman.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.ui.theme.Studio
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val STEP = 5
private const val TICKS = 36 // 5 minutes to 3 hours

/** Pick a length by tapping or sliding along the ruler. */
@Composable
fun DurationRuler(minutes: Int, description: String, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val current by rememberUpdatedState(minutes)
    // The gesture handlers outlive recompositions, so they must not keep the first callback.
    val change by rememberUpdatedState(onChange)
    fun at(x: Float, width: Int) = (ceil(x / width * TICKS).toInt().coerceIn(1, TICKS)) * STEP
    // A small tick for every new length under the finger.
    fun pick(value: Int) {
        if (value != current) haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        change(value)
    }

    Ticks(
        lit = minutes.coerceIn(STEP, TICKS * STEP) / STEP,
        marker = true,
        modifier = modifier
            .semantics {
                stateDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(minutes.toFloat(), 5f..180f, TICKS - 2)
                setProgress { target ->
                    onChange((target / STEP).roundToInt().coerceIn(1, TICKS) * STEP)
                    true
                }
            }
            .pointerInput(Unit) { detectTapGestures { pick(at(it.x, size.width)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> pick(at(change.position.x, size.width)) } },
    )
}

/** The same ruler, emptying as a session runs. */
@Composable
fun DrainRuler(fraction: Float, modifier: Modifier = Modifier) {
    Ticks(lit = ceil(fraction.coerceIn(0f, 1f) * TICKS).toInt(), marker = false, modifier = modifier)
}

@Composable
private fun Ticks(lit: Int, marker: Boolean, modifier: Modifier) {
    val on = Studio.palette.text
    val off = Color(0xFF3A3A3D)
    Canvas(modifier.fillMaxWidth().height(48.dp)) {
        val gap = size.width / TICKS
        for (tick in 1..TICKS) {
            val selected = marker && tick == lit
            val height = when {
                selected -> size.height
                tick % 6 == 0 -> size.height * 0.7f
                else -> size.height * 0.42f
            }
            val x = gap * (tick - 0.5f)
            drawLine(
                color = if (tick <= lit) on else off,
                start = Offset(x, size.height),
                end = Offset(x, size.height - height),
                strokeWidth = if (selected) 4.dp.toPx() else 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
