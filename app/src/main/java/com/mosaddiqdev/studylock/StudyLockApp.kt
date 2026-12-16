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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun StudyLockApp() {
    val context = LocalContext.current
    val store = remember { AllowedApps(context) }
    var allowed by remember { mutableStateOf(store.load()) }
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var remaining by remember { mutableLongStateOf(Session(context).remainingMillis()) }
    var permissions by remember { mutableStateOf(Permissions.read(context)) }
    // The user changes permissions in system Settings, so read them again on return.
    LifecycleResumeEffect(Unit) {
        permissions = Permissions.read(context)
        if (Session(context).remainingMillis() > 0) LockService.start(context)
        onPauseOrDispose {}
    }
    LaunchedEffect(Unit) {
        while (true) {
            remaining = Session(context).remainingMillis()
            delay(500)
        }
    }
    // Reading names and icons is slow on some phones, so keep it off the main thread.
    val apps by produceState<List<AppInfo>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { installedApps(context) }
    }

    BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }

    Surface(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = if (remaining > 0) Screen.Session else screen,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            // Stay readable on tablets, foldables and phones held sideways.
            modifier = Modifier
                .safeDrawingPadding()
                .wrapContentWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp),
            label = "screen",
        ) { shown ->
            when (shown) {
                Screen.Session -> SessionScreen(
                    remaining = remaining,
                    onStop = {
                        LockService.stop(context)
                        remaining = 0
                    },
                )
                Screen.Picker -> PickerScreen(
                    apps = apps,
                    allowed = allowed,
                    onAllowedChange = {
                        allowed = it
                        store.save(it)
                    },
                    onDone = { screen = Screen.Home },
                )
                Screen.Permissions -> PermissionsScreen(permissions, onDone = { screen = Screen.Home })
                Screen.Home -> HomeScreen(
                    chosen = apps?.filter { it.packageName in allowed },
                    ready = permissions.canLock,
                    onChooseApps = { screen = Screen.Picker },
                    onSetUp = { screen = Screen.Permissions },
                    onLock = { minutes ->
                        Session(context).start(minutes)
                        LockService.start(context)
                        remaining = Session(context).remainingMillis()
                    },
                )
            }
        }
    }
}

private enum class Screen { Home, Picker, Permissions, Session }
