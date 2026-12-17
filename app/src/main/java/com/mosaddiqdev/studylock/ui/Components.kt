package com.mosaddiqdev.studylock.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R

private val KeyShape = RoundedCornerShape(18.dp)
private val LightFace = Brush.verticalGradient(listOf(Color(0xFFFBFAF8), Color(0xFFE2E1DD)))
private val DarkFace = Brush.verticalGradient(listOf(Color(0xFF242426), Color(0xFF1C1C1E)))

/** A soft key: lit top edge, shaded bottom edge, and a 1 dp drop when pressed. */
@Composable
fun KeyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondary: Boolean = false,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val drop by animateDpAsState(if (pressed) 1.dp else 0.dp, tween(120), label = "press")

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .offset(y = drop)
            .heightIn(min = 56.dp)
            .dropShadow(KeyShape, Shadow(radius = 12.dp, color = Color(0x55000000), offset = DpOffset(0.dp, 5.dp - drop * 4)))
            .clip(KeyShape)
            .background(if (secondary) DarkFace else LightFace)
            .innerShadow(KeyShape, Shadow(radius = 0.dp, color = if (secondary) Color(0x14FFFFFF) else Color.White, offset = DpOffset(0.dp, 1.dp)))
            .innerShadow(KeyShape, Shadow(radius = 5.dp, color = Color(0x26000000), offset = DpOffset(0.dp, if (pressed) 3.dp else (-3).dp)))
            .clickable(interaction, ripple(), enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = when {
                !enabled -> MaterialTheme.colorScheme.outline
                secondary -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onPrimary
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

/** A scrolling page with its actions pinned to the bottom, within thumb reach. */
@Composable
fun Page(actions: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f)) {
            // At least as tall as the space, so weighted spacers work and long pages still scroll.
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                content = content,
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(vertical = 12.dp),
            content = actions,
        )
    }
}

/** The margins every screen shares. */
@Composable
fun AppFrame(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        // Stay readable on tablets, foldables and phones held sideways.
        Box(Modifier.safeDrawingPadding().wrapContentWidth().widthIn(max = 560.dp).padding(horizontal = 24.dp)) {
            content()
        }
    }
}

@Composable
fun Title(text: String, help: String? = null) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLarge,
        modifier = Modifier.padding(top = 32.dp, bottom = 12.dp).semantics { heading() },
    )
    if (help != null) {
        Text(help, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 20.dp))
    }
}

/** A full-width row: a name, an optional second line, and something at either end. */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: ImageBitmap? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxWidth().heightIn(min = 68.dp).padding(vertical = 8.dp),
    ) {
        if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(40.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing()
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun CheckMark(checked: Boolean) {
    val shape = RoundedCornerShape(9.dp)
    val look = if (checked) {
        Modifier.background(LightFace, shape)
    } else {
        Modifier.border(2.dp, MaterialTheme.colorScheme.outline, shape)
    }
    Box(Modifier.size(28.dp).then(look), contentAlignment = Alignment.Center) {
        if (checked) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(5.dp),
            )
        }
    }
}

@Composable
fun CheckRow(title: String, icon: ImageBitmap, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListRow(
        title = title,
        icon = icon,
        modifier = Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange),
    ) { CheckMark(checked) }
}

/** A small key that is either chosen or not. */
@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton,
    padding: Dp = 16.dp,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) LightFace else DarkFace)
            .innerShadow(shape, Shadow(radius = 0.dp, color = if (selected) Color.White else Color(0x14FFFFFF), offset = DpOffset(0.dp, 1.dp)))
            .innerShadow(shape, Shadow(radius = 3.dp, color = Color(0x26000000), offset = DpOffset(0.dp, (-2).dp)))
            .selectable(selected, role = role, onClick = onClick)
            .padding(horizontal = padding),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** A sunken surface for something you read or fill in. */
fun Modifier.well(): Modifier {
    val shape = RoundedCornerShape(18.dp)
    return clip(shape)
        .background(Color(0xFF151517))
        .innerShadow(shape, Shadow(radius = 6.dp, color = Color(0x80000000), offset = DpOffset(0.dp, 2.dp)))
}

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    textStyle: TextStyle = LocalTextStyle.current,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    TextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = modifier.fillMaxWidth().well(),
    )
}

@Composable
fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp).semantics { heading() },
    )
}
