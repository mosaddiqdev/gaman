package com.mosaddiqdev.studylock.ui.screens.lock

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.data.AppInfo
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType

/** Screen 6. [apps] is null while the list is loading. Settings is shown apart because it can never be chosen. */
@Composable
fun PickerScreen(
    title: String,
    help: String,
    apps: List<AppInfo>?,
    chosen: Set<String>,
    locked: AppInfo?,
    onChange: (Set<String>) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = apps?.filter { it.label.contains(query.trim(), ignoreCase = true) }
    Column(Modifier.fillMaxSize()) {
        TopBar(title, onBack)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(help, style = StudioType.body, color = Studio.palette.muted, modifier = Modifier.padding(horizontal = 8.dp))
            WellField(query, { query = it }, stringResource(R.string.search), icon = Ph.MagnifyingGlass, minHeight = 52)
        }
        Spacer(Modifier.height(12.dp))
        when {
            shown == null -> Text(stringResource(R.string.loading), style = StudioType.body, color = Studio.palette.muted, modifier = Modifier.padding(24.dp).weight(1f))
            shown.isEmpty() -> Text(stringResource(R.string.no_match), style = StudioType.body, color = Studio.palette.muted, modifier = Modifier.padding(24.dp).weight(1f))
            else -> LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                item {
                    Tray {
                        shown.forEachIndexed { index, app ->
                            if (index > 0) TrayDivider()
                            val on = app.packageName in chosen
                            TrayRow(
                                app.label,
                                appIcon = app.icon,
                                modifier = Modifier.toggleable(on, role = Role.Checkbox) { checked ->
                                    onChange(if (checked) chosen + app.packageName else chosen - app.packageName)
                                },
                                trailing = { CheckBox(on) },
                            )
                        }
                    }
                }
                if (locked != null && query.isBlank()) {
                    item {
                        Spacer(Modifier.height(12.dp))
                        Tray {
                            TrayRow(
                                locked.label,
                                detail = stringResource(R.string.always_locked),
                                appIcon = locked.icon,
                                trailing = {
                                    Icon(painterResource(Ph.LockSimple.res), null, tint = Studio.palette.faint, modifier = Modifier.size(20.dp))
                                },
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
        Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp)) {
            KeyButton(pluralStringResource(R.plurals.keep_apps, chosen.size, chosen.size), onDone)
        }
    }
}
