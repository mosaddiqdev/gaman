package com.mosaddiqdev.gaman.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import com.mosaddiqdev.gaman.ui.theme.Tone
import com.mosaddiqdev.gaman.ui.theme.color

private val KeyShape = RoundedCornerShape(19.dp)
private val LightFace = Brush.verticalGradient(listOf(Color(0xFFFBFAF8), Color(0xFFE2E1DD)))
private val DimFace = Brush.verticalGradient(listOf(Color(0xFF262628), Color(0xFF1D1D1F)))

enum class KeyLook { Light, Dim }

/**
 * The one primary button. Light is the action to take, dim is the way out.
 * A lit top edge and a shaded bottom edge make it feel pressable; it sinks 1 dp when pressed.
 */
@Composable
fun KeyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    look: KeyLook = KeyLook.Light,
    enabled: Boolean = true,
    icon: Ph? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val pressed by interaction.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed) 1.dp else 0.dp, tween(110), label = "press")
    val light = look == KeyLook.Light
    val content = when {
        !enabled -> Color(0xFF6E6E73)
        light -> Color(0xFF121213)
        else -> Studio.palette.text
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .offset(y = drop)
            .heightIn(min = 58.dp)
            .then(
                if (enabled) {
                    Modifier.dropShadow(KeyShape, Shadow(radius = 12.dp, color = Color(0x59000000), offset = DpOffset(0.dp, 5.dp - drop * 4)))
                } else {
                    Modifier
                },
            )
            .clip(KeyShape)
            .then(
                when {
                    !enabled -> Modifier.background(Studio.palette.tray)
                    light -> Modifier.background(LightFace)
                    else -> Modifier.background(DimFace)
                },
            )
            .then(
                if (enabled) {
                    Modifier
                        .innerShadow(KeyShape, Shadow(radius = 0.dp, color = if (light) Color.White else Color(0x14FFFFFF), offset = DpOffset(0.dp, 1.dp)))
                        .innerShadow(KeyShape, Shadow(radius = 5.dp, color = Color(0x26000000), offset = DpOffset(0.dp, if (pressed) 3.dp else (-3).dp)))
                } else {
                    Modifier
                },
            )
            .clickable(interaction, ripple(), enabled = enabled, role = Role.Button, onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onClick()
            }),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (icon != null) Icon(painterResource(icon.res), null, tint = content, modifier = Modifier.size(22.dp))
            Text(
                text,
                style = StudioType.button,
                color = content,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A 44 dp square button that holds one icon. */
@Composable
fun SoftButton(icon: Ph, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .clip(shape)
            .background(Studio.palette.tray)
            .innerShadow(shape, Shadow(radius = 0.dp, color = Color(0x0FFFFFFF), offset = DpOffset(0.dp, 1.dp)))
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
    ) {
        Icon(painterResource(icon.res), contentDescription = description, tint = Studio.palette.text, modifier = Modifier.size(22.dp))
    }
}

/** A quiet text-only action, for the way out of a screen. */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, tone: Tone = Tone.Neutral, enabled: Boolean = true) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Text(
            text,
            style = StudioType.chip,
            color = if (tone == Tone.Neutral) Studio.palette.muted else tone.color(),
        )
    }
}
