package com.mosaddiqdev.studylock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun StudyLockApp() {
    val context = LocalContext.current
    val store = remember { AllowedApps(context) }
    var allowed by remember { mutableStateOf(store.load()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    // Reading names and icons is slow on some phones, so keep it off the main thread.
    val apps by produceState<List<AppInfo>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { installedApps(context) }
    }

    BackHandler(enabled = picking) { picking = false }

    Surface(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = picking,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            modifier = Modifier.safeDrawingPadding().padding(horizontal = 20.dp),
            label = "screen",
        ) { showPicker ->
            if (showPicker) {
                PickerScreen(
                    apps = apps,
                    allowed = allowed,
                    onAllowedChange = {
                        allowed = it
                        store.save(it)
                    },
                    onDone = { picking = false },
                )
            } else {
                HomeScreen(
                    chosen = apps?.filter { it.packageName in allowed },
                    onChooseApps = { picking = true },
                )
            }
        }
    }
}
