package com.mosaddiqdev.studylock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(PrimaryGradient)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
    }
}

/** A full-width app row. Pass [onCheckedChange] to make it selectable. */
@Composable
fun AppRow(app: AppInfo, checked: Boolean = false, onCheckedChange: ((Boolean) -> Unit)? = null) {
    val selectable = if (onCheckedChange == null) {
        Modifier
    } else {
        Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp).then(selectable),
    ) {
        Image(app.icon, contentDescription = null, modifier = Modifier.size(40.dp))
        Text(app.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (onCheckedChange != null) CheckMark(checked)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun CheckMark(checked: Boolean) {
    val shape = RoundedCornerShape(8.dp)
    val look = if (checked) {
        Modifier.background(PrimaryGradient, shape)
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
