package com.mosaddiqdev.studylock.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import com.mosaddiqdev.studylock.ui.theme.Tone

/** What a screen shows when there is nothing to list: what is missing, and what to do about it. */
@Composable
fun EmptyState(icon: Ph, title: String, help: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconTile(icon, size = 64)
        Spacer(Modifier.height(4.dp))
        Text(title, style = StudioType.row, color = Studio.palette.text, textAlign = TextAlign.Center)
        Text(help, style = StudioType.body, color = Studio.palette.muted, textAlign = TextAlign.Center)
    }
}

/** Grey rows that breathe while a list loads, so the page doesn't jump when it arrives. */
@Composable
fun SkeletonRows(count: Int, description: String, modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse",
    )
    Tray(modifier.semantics { contentDescription = description }) {
        repeat(count) { index ->
            if (index > 0) TrayDivider()
            Row(
                Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp).alpha(pulse).clearAndSetSemantics {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Studio.palette.tile))
                Box(Modifier.height(14.dp).width((120 + (index * 37) % 90).dp).clip(RoundedCornerShape(7.dp)).background(Studio.palette.tile))
            }
        }
    }
}
