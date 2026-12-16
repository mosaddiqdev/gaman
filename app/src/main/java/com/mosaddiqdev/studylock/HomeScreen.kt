package com.mosaddiqdev.studylock

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** [chosen] is null while the app list is still loading. */
@Composable
fun HomeScreen(chosen: List<AppInfo>?, onChooseApps: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.home_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(top = 32.dp).semantics { heading() },
        )
        Text(
            text = stringResource(R.string.home_help),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
        )
        LazyColumn(Modifier.weight(1f)) {
            when {
                chosen == null -> item { Text(stringResource(R.string.loading)) }
                chosen.isEmpty() -> item { Text(stringResource(R.string.home_none)) }
                else -> items(chosen, key = { it.packageName }) { AppRow(it) }
            }
        }
        PrimaryButton(
            text = stringResource(if (chosen.isNullOrEmpty()) R.string.choose_apps else R.string.change_apps),
            onClick = onChooseApps,
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}
