package com.mosaddiqdev.gaman.ui.components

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.data.AppInfo
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType
import com.mosaddiqdev.gaman.ui.theme.Tone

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
    BoxWithConstraints(modifier) {
        // As many 44 dp places as fit with 10 dp between them, less one for the plus.
        val places = ((maxWidth + 10.dp) / 54.dp).toInt() - if (onEdit != null) 1 else 0
        // Five icons at most; when some are left over, their count takes a place too.
        val shown = if (apps.size <= minOf(5, places)) apps.size else minOf(5, places - 1).coerceAtLeast(0)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            apps.take(shown).forEach { AppIcon(it, 44) }
            if (apps.size > shown) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Studio.palette.tile), contentAlignment = Alignment.Center) {
                    Text("+${apps.size - shown}", style = StudioType.chip, color = Studio.palette.text, maxLines = 1)
                }
            }
            if (onEdit != null) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Studio.palette.tile).tap(onClick = onEdit),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        androidx.compose.ui.res.painterResource(Ph.Plus.res),
                        contentDescription = stringResource(R.string.change_apps),
                        tint = Studio.palette.text,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** A grid cell: icon over name. Tap opens the app. */
@Composable
fun AppCell(app: AppInfo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).tap(onClick = onClick).padding(vertical = 10.dp, horizontal = 4.dp),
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
            val day = today.minusDays((minutes.lastIndex - index).toLong()).dayOfWeek
            val spoken = day.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()) +
                ", " + stringResource(R.string.minutes, (value / 60_000L).toInt())
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = spoken },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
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
                    day.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault()),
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

/** A countdown that always stays on one line: smaller with hours in it, and smaller still to fit. */
@Composable
fun BigNumber(text: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val style = StudioType.figures(if (text.length > 5) 72f else 96f)
        val width = rememberTextMeasurer().measure(text, style, softWrap = false, maxLines = 1).size.width
        val fitted = if (width > constraints.maxWidth) {
            val scale = constraints.maxWidth.toFloat() / width
            style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale)
        } else {
            style
        }
        Text(text, style = fitted, color = Studio.palette.text, maxLines = 1, softWrap = false)
    }
}
