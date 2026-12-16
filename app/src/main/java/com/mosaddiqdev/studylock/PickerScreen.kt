package com.mosaddiqdev.studylock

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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun PickerScreen(
    apps: List<AppInfo>?,
    allowed: Set<String>,
    onAllowedChange: (Set<String>) -> Unit,
    onDone: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.picker_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(top = 32.dp, bottom = 16.dp).semantics { heading() },
        )
        TextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.search)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        val matches = apps?.filter { it.label.contains(query.trim(), ignoreCase = true) }
        LazyColumn(Modifier.weight(1f).padding(top = 8.dp)) {
            when {
                matches == null -> item { Text(stringResource(R.string.loading)) }
                matches.isEmpty() -> item { Text(stringResource(R.string.no_match)) }
                else -> items(matches, key = { it.packageName }) { app ->
                    AppRow(
                        app = app,
                        checked = app.packageName in allowed,
                        onCheckedChange = { checked ->
                            onAllowedChange(if (checked) allowed + app.packageName else allowed - app.packageName)
                        },
                    )
                }
            }
        }

        val count = apps?.count { it.packageName in allowed } ?: 0
        Text(
            text = pluralStringResource(R.plurals.selected_count, count, count),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 12.dp),
        )
        PrimaryButton(stringResource(R.string.done), onDone, Modifier.padding(vertical = 12.dp))
    }
}
