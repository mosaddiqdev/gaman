package com.mosaddiqdev.studylock.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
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
    onChange: (Set<String>) -> Unit,
    onDone: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = apps?.filter { it.label.contains(query.trim(), ignoreCase = true) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f)) {
            item {
                Title(title, help)
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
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
        }
        Text(
            text = stringResource(R.string.settings_locked),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        KeyButton(stringResource(R.string.done), onDone, Modifier.padding(vertical = 12.dp))
    }
}
