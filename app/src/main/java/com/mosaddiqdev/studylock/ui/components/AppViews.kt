package com.mosaddiqdev.studylock.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.data.AppInfo
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import com.mosaddiqdev.studylock.ui.theme.Tone

/** The real icon of an installed app. */
@Composable
fun AppIcon(app: AppInfo, size: Int = 44, modifier: Modifier = Modifier) {
    Image(app.icon, contentDescription = null, modifier = modifier.size(size.dp))
}

/** A round letter for a person, since there are no photos. */
@Composable
fun Avatar(name: String, size: Int = 44, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size.dp).clip(CircleShape).background(Studio.palette.tile),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.take(1).uppercase(),
            style = StudioType.figures(size * 0.42f, androidx.compose.ui.text.font.FontWeight.SemiBold),
            color = Studio.palette.text,
        )
    }
}

/** Icons of the apps that stay open, then a plus to change them. */
@Composable
fun AppStrip(apps: List<AppInfo>, onEdit: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        apps.take(5).forEach { AppIcon(it, 44) }
        if (apps.size > 5) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Studio.palette.tile), contentAlignment = Alignment.Center) {
                Text("+${apps.size - 5}", style = StudioType.chip, color = Studio.palette.text)
            }
        }
        if (onEdit != null) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Studio.palette.tile).clickable(role = Role.Button, onClick = onEdit),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.Icon(
                    androidx.compose.ui.res.painterResource(Ph.Plus.res),
                    contentDescription = null,
                    tint = Studio.palette.text,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** A grid cell: icon over name. Tap opens the app. */
@Composable
fun AppCell(app: AppInfo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppIcon(app, 52)
        Text(
            app.label,
            style = StudioType.detail,
            color = Studio.palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** Seven bars with their weekday below, oldest first, today last and brightest. */
@Composable
fun WeekBars(minutes: List<Long>, modifier: Modifier = Modifier) {
    val top = (minutes.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val today = java.time.LocalDate.now()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        minutes.forEachIndexed { index, value ->
            val last = index == minutes.lastIndex
            val fraction = (value.toFloat() / top).coerceIn(0.08f, 1f)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (last) Color(0xFFEFEEEB) else Studio.palette.tile),
                    )
                }
                Text(
                    today.minusDays((minutes.lastIndex - index).toLong()).dayOfWeek
                        .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault()),
                    style = StudioType.detail.copy(fontSize = StudioType.sp(11f)),
                    color = if (last) Studio.palette.text else Studio.palette.faint,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Apps in rows of four. */
@Composable
fun AppGrid(apps: List<AppInfo>, onOpen: (AppInfo) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        apps.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { AppCell(it, { onOpen(it) }, Modifier.weight(1f)) }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A countdown that always stays on one line: smaller once it has hours in it. */
@Composable
fun BigNumber(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = StudioType.figures(if (text.length > 5) 72f else 96f),
        color = Studio.palette.text,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}
