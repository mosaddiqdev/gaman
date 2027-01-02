package com.mosaddiqdev.gaman.ui.screens.lock

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.data.AppInfo
import com.mosaddiqdev.gaman.ui.components.*
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType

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
    /** Apps whose notifications come through. Null where notifications don't apply. */
    notify: Set<String>? = null,
    onNotify: (Set<String>) -> Unit = {},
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
            shown == null -> Box(Modifier.weight(1f).padding(horizontal = 16.dp)) { SkeletonRows(6, stringResource(R.string.loading)) }
            shown.isEmpty() -> EmptyState(Ph.MagnifyingGlass, stringResource(R.string.no_match_title, query.trim()), stringResource(R.string.no_match), Modifier.weight(1f))
            else -> LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                if (notify != null && query.isBlank()) {
                    item {
                        val any = notify.isNotEmpty()
                        Tray(Modifier.padding(bottom = 12.dp)) {
                            TrayRow(
                                stringResource(R.string.notify_title),
                                detail = stringResource(if (any) R.string.notify_on_help else R.string.notify_off_help),
                                icon = if (any) Ph.Bell else Ph.BellSlash,
                                trailing = { Switch(any, { on -> onNotify(if (on) chosen else emptySet()) }, stringResource(R.string.notify_title)) },
                            )
                        }
                    }
                }
                item {
                    Tray {
                        shown.forEachIndexed { index, app ->
                            if (index > 0) TrayDivider()
                            val on = app.packageName in chosen
                            TrayRow(
                                app.label,
                                appIcon = app.icon,
                                modifier = Modifier.tapToggle(on, Role.Checkbox) { checked ->
                                    onChange(if (checked) chosen + app.packageName else chosen - app.packageName)
                                },
                                trailing = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (on && notify != null) {
                                            BellToggle(app.label, app.packageName in notify) { allow ->
                                                onNotify(if (allow) notify + app.packageName else notify - app.packageName)
                                            }
                                        }
                                        CheckBox(on)
                                    }
                                },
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

/** The bell at the end of an allowed app's row: lit when its notifications come through. */
@Composable
private fun BellToggle(app: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val label = stringResource(if (on) R.string.notify_on_for else R.string.notify_off_for, app)
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) Studio.palette.tile else Color.Transparent)
            .tapToggle(on, Role.Switch, onChange)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource((if (on) Ph.Bell else Ph.BellSlash).res),
            null,
            tint = if (on) Studio.palette.text else Studio.palette.faint,
            modifier = Modifier.size(20.dp),
        )
    }
}
