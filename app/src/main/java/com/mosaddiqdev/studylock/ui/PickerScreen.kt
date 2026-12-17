package com.mosaddiqdev.studylock.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.data.AppInfo

/** [apps] is null while the list loads. */
@Composable
fun PickerScreen(
    title: String,
    help: String,
    apps: List<AppInfo>?,
    chosen: Set<String>,
    locked: AppInfo?,
    onChange: (Set<String>) -> Unit,
    onDone: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    // Chosen ones start at the top. The order then holds still while ticking.
    val sorted = remember(apps) { apps?.sortedBy { it.packageName !in chosen } }
    val matches = sorted?.filter { it.label.contains(query.trim(), ignoreCase = true) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f)) {
            item {
                Title(title, help)
                Field(query, { query = it }, stringResource(R.string.search))
            }
            when {
                matches == null -> item { Text(stringResource(R.string.loading), Modifier.padding(top = 16.dp)) }
                matches.isEmpty() -> item { Text(stringResource(R.string.no_match), Modifier.padding(top = 16.dp)) }
                else -> items(matches, key = { it.packageName }) { app ->
                    CheckRow(app.label, app.icon, app.packageName in chosen) { checked ->
                        onChange(if (checked) chosen + app.packageName else chosen - app.packageName)
                    }
                }
            }
            if (locked != null && query.isBlank()) {
                item {
                    ListRow(
                        locked.label,
                        Modifier.alpha(0.45f),
                        detail = stringResource(R.string.always_locked),
                        icon = locked.icon,
                    )
                }
            }
        }
        val count = apps?.count { it.packageName in chosen } ?: 0
        KeyButton(
            if (count == 0) stringResource(R.string.done) else pluralStringResource(R.plurals.keep_apps, count, count),
            onDone,
            Modifier.padding(vertical = 12.dp),
        )
    }
}
