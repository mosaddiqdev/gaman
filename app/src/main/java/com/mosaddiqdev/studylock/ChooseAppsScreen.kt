package com.mosaddiqdev.studylock

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ChooseAppsScreen() {
    val context = LocalContext.current
    val store = remember { AllowedApps(context) }
    var allowed by remember { mutableStateOf(store.load()) }
    // Reading app names is slow on some phones, so keep it off the main thread.
    val apps by produceState<List<AppInfo>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { installedApps(context) }
    }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = 20.dp)) {
            Text(
                text = stringResource(R.string.choose_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 32.dp).semantics { heading() },
            )
            Text(
                text = stringResource(R.string.choose_help),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )

            val list = apps
            when {
                list == null -> Text(stringResource(R.string.loading))
                list.isEmpty() -> Text(stringResource(R.string.no_apps))
                else -> {
                    Text(
                        text = stringResource(R.string.selected_count, list.count { it.packageName in allowed }),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    HorizontalDivider()
                    LazyColumn(Modifier.weight(1f)) {
                        items(list, key = { it.packageName }) { app ->
                            AppRow(
                                label = app.label,
                                checked = app.packageName in allowed,
                                onCheckedChange = { checked ->
                                    allowed = if (checked) allowed + app.packageName else allowed - app.packageName
                                    store.save(allowed)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
    ) {
        Text(label, Modifier.weight(1f).padding(end = 16.dp))
        Checkbox(checked = checked, onCheckedChange = null)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
