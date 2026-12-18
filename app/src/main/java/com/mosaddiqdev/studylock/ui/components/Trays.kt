package com.mosaddiqdev.studylock.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import com.mosaddiqdev.studylock.ui.theme.Tone
import com.mosaddiqdev.studylock.ui.theme.color
import com.mosaddiqdev.studylock.ui.theme.wash

val TrayShape = RoundedCornerShape(24.dp)

/** The surface everything sits on: one tone lighter than the page, with a lit top edge. */
@Composable
fun Tray(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(TrayShape)
            .background(Studio.palette.tray)
            .innerShadow(TrayShape, Shadow(radius = 0.dp, color = Color(0x0DFFFFFF), offset = DpOffset(0.dp, 1.dp))),
        content = content,
    )
}

/** A hairline between rows of one tray, starting under the text. */
@Composable
fun TrayDivider(inset: Boolean = true) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = if (inset) 72.dp else 16.dp, end = 16.dp)
            .height(1.dp)
            .background(Studio.palette.line),
    )
}

/** The small rounded square that carries an icon. [tone] colours it only when it means something. */
@Composable
fun IconTile(icon: Ph, modifier: Modifier = Modifier, tone: Tone = Tone.Neutral, size: Int = 44) {
    Box(
        modifier.size(size.dp).clip(RoundedCornerShape(13.dp)).background(tone.wash()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon.res),
            contentDescription = null,
            tint = if (tone == Tone.Neutral) Studio.palette.text else tone.color(),
            modifier = Modifier.size((size / 2).dp),
        )
    }
}

/** A row inside a tray: tile or app icon, a name, a second line, and something at the end. */
@Composable
fun TrayRow(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: Ph? = null,
    appIcon: ImageBitmap? = null,
    tone: Tone = Tone.Neutral,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) IconTile(icon, tone = tone)
        if (appIcon != null) Image(appIcon, null, Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = StudioType.row, color = Studio.palette.text)
            if (detail != null) Text(detail, style = StudioType.detail, color = Studio.palette.muted)
        }
        trailing?.invoke()
    }
}

/** The ›  at the end of a row that opens something. */
@Composable
fun Chevron() {
    Icon(painterResource(Ph.CaretRightBold.res), null, tint = Studio.palette.faint, modifier = Modifier.size(16.dp))
}

/** A short label above a group of rows. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = StudioType.label,
        color = Studio.palette.muted,
        modifier = modifier.padding(start = 8.dp, top = 8.dp).semantics { heading() },
    )
}
