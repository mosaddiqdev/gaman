package com.mosaddiqdev.gaman.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import com.mosaddiqdev.gaman.ui.theme.Tone
import com.mosaddiqdev.gaman.ui.theme.color
import com.mosaddiqdev.gaman.ui.theme.wash

private val Selected = Brush.verticalGradient(listOf(Color(0xFF2C2C2F), Color(0xFF222224)))
private val Light = Brush.verticalGradient(listOf(Color(0xFFFBFAF8), Color(0xFFE2E1DD)))

/**
 * Pick one of a few. When the labels don't fit on one line the row scrolls sideways
 * instead of squashing them.
 */
@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrolls: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val track = RoundedCornerShape(18.dp)
    val pill = RoundedCornerShape(14.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(track)
            .background(Color(0xFF161617))
            .innerShadow(track, Shadow(radius = 5.dp, color = Color(0x80000000), offset = DpOffset(0.dp, 2.dp)))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            (if (scrolls) Modifier.weight(1f).horizontalScroll(rememberScrollState()) else Modifier.weight(1f)),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEachIndexed { index, label ->
                val on = index == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = (if (scrolls) Modifier else Modifier.weight(1f))
                        .heightIn(min = 44.dp)
                        .clip(pill)
                        .then(if (on) Modifier.background(Selected) else Modifier)
                        .then(
                            if (on) Modifier.innerShadow(pill, Shadow(radius = 0.dp, color = Color(0x14FFFFFF), offset = DpOffset(0.dp, 1.dp))) else Modifier,
                        )
                        .tapSelect(on, Role.Tab) { onSelect(index) }
                        // Equal shares are tight on a narrow phone, so they keep less room at the sides.
                        .padding(horizontal = if (scrolls) 10.dp else 4.dp),
                ) {
                    Text(
                        label,
                        style = StudioType.chip,
                        color = if (on) Studio.palette.text else Studio.palette.muted,
                        textAlign = TextAlign.Center,
                        maxLines = if (scrolls) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        trailing?.invoke()
    }
}

/** A choice that is on or off: a weekday, a length. */
@Composable
fun Chip(
    text: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton,
    /** Room at each side. Chips sharing a narrow row need none. */
    sides: Dp = 16.dp,
) {
    val shape = RoundedCornerShape(14.dp)
    val back by animateColorAsState(if (on) Color(0xFFEFEEEB) else Studio.palette.tray, tween(120), label = "chip")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(back)
            .innerShadow(shape, Shadow(radius = 0.dp, color = if (on) Color.White else Color(0x0FFFFFFF), offset = DpOffset(0.dp, 1.dp)))
            .tapSelect(on, role, onClick)
            .padding(horizontal = sides),
    ) {
        Text(text, style = StudioType.chip, color = if (on) Color(0xFF121213) else Studio.palette.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The square tick in app and day lists. Green once chosen, because it means yes. */
@Composable
fun CheckBox(checked: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier
            .size(28.dp)
            .clip(shape)
            .then(
                if (checked) {
                    Modifier.background(Brush.verticalGradient(listOf(Color(0xFF8FDDAA), Color(0xFF6BC38C))))
                } else {
                    Modifier.border(2.dp, Studio.palette.faint, shape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(painterResource(Ph.CheckBold.res), null, tint = Color(0xFF0F2A19), modifier = Modifier.size(16.dp))
    }
}

/** A real switch: 48 by 30, the knob slides. */
@Composable
fun Switch(checked: Boolean, onChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier) {
    val offset by animateDpAsState(if (checked) 20.dp else 2.dp, tween(140), label = "knob")
    Box(
        modifier
            .size(width = 48.dp, height = 30.dp)
            .clip(CircleShape)
            .then(if (checked) Modifier.background(Light) else Modifier.background(Studio.palette.tile))
            .tapToggle(checked, Role.Switch, onChange)
            .semantics { contentDescription = label },
    ) {
        Box(
            Modifier
                .offset(x = offset, y = 2.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(if (checked) Color(0xFF1A1A1C) else Studio.palette.muted),
        )
    }
}

/** A small tinted label: a state, never a decoration. */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier, tone: Tone = Tone.Neutral, icon: Ph? = null) {
    Row(
        modifier
            .clip(CircleShape)
            .background(if (tone == Tone.Neutral) Studio.palette.tile else tone.color().copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val tint = if (tone == Tone.Neutral) Studio.palette.muted else tone.color()
        if (icon != null) Icon(painterResource(icon.res), null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text, style = StudioType.detail, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** An action in the shape of a pill, such as Allow. */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, tone: Tone = Tone.Wait) {
    Box(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(tone.color())
            .tap(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = StudioType.chip, color = Color(0xFF121213), maxLines = 1)
    }
}
