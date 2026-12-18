package com.mosaddiqdev.studylock.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import com.mosaddiqdev.studylock.ui.theme.Tone
import com.mosaddiqdev.studylock.ui.theme.color

private val WellShape = RoundedCornerShape(18.dp)

/** A sunken surface for something you type or read. */
fun Modifier.well(): Modifier = this
    .clip(WellShape)
    .background(Color(0xFF151517))
    .innerShadow(WellShape, Shadow(radius = 6.dp, color = Color(0x80000000), offset = DpOffset(0.dp, 2.dp)))

/** A text field in a well, with an optional icon in front. */
@Composable
fun WellField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    icon: Ph? = null,
    singleLine: Boolean = true,
    minHeight: Int = 64,
    keyboard: KeyboardType = KeyboardType.Text,
    tone: Tone = Tone.Neutral,
    focus: FocusRequester? = null,
) {
    Row(
        modifier.fillMaxWidth().well().heightIn(min = minHeight.dp).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon.res),
                null,
                tint = if (tone == Tone.Neutral) Studio.palette.muted else tone.color(),
                modifier = Modifier.size(22.dp),
            )
        }
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = StudioType.body, color = Studio.palette.faint)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = singleLine,
                textStyle = StudioType.body.copy(color = Studio.palette.text),
                cursorBrush = SolidColor(Studio.palette.text),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                modifier = Modifier.fillMaxWidth().then(if (focus != null) Modifier.focusRequester(focus) else Modifier),
            )
        }
    }
}

/** A time or date shown in a well with its label above; tapping opens the picker. */
@Composable
fun PickWell(label: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .well()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = StudioType.detail, color = Studio.palette.muted)
        Text(value, style = StudioType.figures(26f), color = Studio.palette.text, maxLines = 1)
    }
}

/**
 * Six boxes for a code, three and three. One hidden field takes the typing, so paste
 * and the number pad both work.
 */
@Composable
fun CodeBoxes(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, tone: Tone = Tone.Neutral, focus: FocusRequester? = null) {
    val description = value.chunked(1).joinToString(" ")
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().semantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (i in 0 until 6) {
                if (i == 3) Spacer(Modifier.width(6.dp))
                val active = i == value.length
                Box(
                    Modifier
                        .weight(1f)
                        .height(64.dp)
                        .well()
                        .then(if (active) Modifier.border(2.dp, Studio.palette.text, WellShape) else Modifier.border(1.dp, Studio.palette.line, WellShape)),
                    contentAlignment = Alignment.Center,
                ) {
                    val digit = value.getOrNull(i)?.toString().orEmpty()
                    Text(
                        digit,
                        style = StudioType.figures(28f),
                        color = if (tone == Tone.Neutral) Studio.palette.text else tone.color(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        BasicTextField(
            value = value,
            onValueChange = { onChange(it.filter(Char::isDigit).take(6)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            textStyle = StudioType.body.copy(color = Color.Transparent),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier.matchParentSize().then(if (focus != null) Modifier.focusRequester(focus) else Modifier),
        )
    }
}
