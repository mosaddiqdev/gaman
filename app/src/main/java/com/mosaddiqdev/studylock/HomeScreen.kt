package com.mosaddiqdev.studylock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val DURATIONS = listOf(1, 25, 60, 120)

/** [chosen] is null while the app list is still loading. */
@Composable
fun HomeScreen(
    chosen: List<AppInfo>?,
    ready: Boolean,
    onChooseApps: () -> Unit,
    onSetUp: () -> Unit,
    onLock: (minutes: Int) -> Unit,
) {
    var minutes by rememberSaveable { mutableIntStateOf(25) }

    Column(Modifier.fillMaxSize()) {
        // The heading scrolls with the list so short landscape screens stay usable.
        LazyColumn(Modifier.weight(1f)) {
            item {
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.padding(top = 32.dp).semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.home_help),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
                )
                TextButton(onClick = onChooseApps) {
                    Text(stringResource(if (chosen.isNullOrEmpty()) R.string.choose_apps else R.string.change_apps))
                }
            }
            when {
                chosen == null -> item { Text(stringResource(R.string.loading)) }
                chosen.isEmpty() -> item { Text(stringResource(R.string.home_none)) }
                else -> items(chosen, key = { it.packageName }) { AppRow(it) }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            DURATIONS.forEach { option ->
                FilterChip(
                    selected = option == minutes,
                    onClick = { minutes = option },
                    label = { Text(stringResource(R.string.minutes, option)) },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                )
            }
        }
        PrimaryButton(
            text = stringResource(if (ready) R.string.lock_now else R.string.set_up),
            onClick = { if (ready) onLock(minutes) else onSetUp() },
            modifier = Modifier.padding(vertical = 12.dp),
        )
    }
}
