package com.mosaddiqdev.studylock.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role

private val Tint = Color(0x14FFFFFF)

/** Lights the surface the moment a finger lands and lets go slowly, so every tap answers. */
private fun Modifier.pressTint(source: MutableInteractionSource) = composed {
    val pressed by source.collectIsPressedAsState()
    val amount by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 40 else 220), label = "tap")
    drawBehind { if (amount > 0f) drawRect(Tint, alpha = amount) }
}

/** A tap target that lights up while pressed. Use it in place of clickable on rows and cells. */
fun Modifier.tap(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    pressTint(source).clickable(
        interactionSource = source,
        indication = null,
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = onClick,
    )
}

/** A row that switches on and off, with a tick under the finger. */
fun Modifier.tapToggle(checked: Boolean, role: Role, onChange: (Boolean) -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    pressTint(source).toggleable(
        value = checked,
        interactionSource = source,
        indication = null,
        role = role,
        onValueChange = {
            haptic.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onChange(it)
        },
    )
}

/** A row or option that is picked from a group. */
fun Modifier.tapSelect(selected: Boolean, role: Role, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    pressTint(source).selectable(
        selected = selected,
        interactionSource = source,
        indication = null,
        role = role,
        onClick = {
            if (!selected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onClick()
        },
    )
}
