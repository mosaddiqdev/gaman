package com.mosaddiqdev.studylock.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.data.AppInfo
import com.mosaddiqdev.studylock.data.Permissions
import com.mosaddiqdev.studylock.data.Store
import com.mosaddiqdev.studylock.data.installedApps
import com.mosaddiqdev.studylock.lock.Blocklist
import com.mosaddiqdev.studylock.lock.LockService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class Screen { Welcome, FirstGoal, FirstPermissions, FirstApps, Home, Goal, Permissions, Apps, Emergency, Pass, Done }

@Composable
fun StudyLockApp(passRequested: Boolean, onPassRequestHandled: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var screen by rememberSaveable { mutableStateOf(if (store.onboarded) Screen.Home else Screen.Welcome) }
    var permissions by remember { mutableStateOf(Permissions.read(context)) }
    // Bumped whenever saved data may have changed, so it is read again.
    var version by remember { mutableIntStateOf(0) }
    var session by remember { mutableStateOf(store.session()) }
    val apps by produceState<List<AppInfo>?>(initialValue = null) {
        // Reading names and icons is slow on some phones, so keep it off the main thread.
        value = withContext(Dispatchers.IO) {
            val locked = Blocklist.settingsPackages(context)
            installedApps(context).filterNot { it.packageName in locked }
        }
    }

    fun refresh() {
        session = store.session()
        permissions = Permissions.read(context)
        version++
    }

    // Permissions are changed in system Settings, so read them again on return.
    LifecycleResumeEffect(Unit) {
        refresh()
        if (session.running) LockService.start(context)
        onPauseOrDispose {}
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            val now = store.session()
            if (session.running && !now.running) {
                screen = Screen.Done
                version++
            }
            session = now
        }
    }
    LaunchedEffect(passRequested) {
        if (passRequested) {
            screen = Screen.Pass
            onPassRequestHandled()
        }
    }

    val allowed = remember(version) { store.allowedApps }
    val emergency = remember(version) { store.emergencyApps }
    val profile = remember(version) { store.profile }
    val today = remember(version) { store.day() }
    fun chosen(packages: Set<String>) = apps.orEmpty().filter { it.packageName in packages }

    val shown = when {
        !session.running -> if (screen == Screen.Pass) Screen.Home else screen
        screen == Screen.Pass -> Screen.Pass
        else -> null // the running session
    }
    BackHandler(enabled = shown != null && shown !in listOf(Screen.Home, Screen.Welcome)) { screen = Screen.Home }

    Surface(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = shown,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            // Stay readable on tablets, foldables and phones held sideways.
            modifier = Modifier
                .safeDrawingPadding()
                .wrapContentWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp),
            label = "screen",
        ) { target ->
            when (target) {
                null -> RunningScreen(
                    session = session,
                    apps = chosen(allowed),
                    passesLeft = Rules.passesLeft(today),
                    canPass = emergency.isNotEmpty(),
                    onOpen = { app ->
                        context.packageManager.getLaunchIntentForPackage(app.packageName)?.let(context::startActivity)
                    },
                    onPass = { screen = Screen.Pass },
                    onAskToEnd = { store.askToEndEarly(); refresh() },
                    onKeepGoing = { store.cancelEndEarly(); refresh() },
                    onEnd = {
                        store.endEarly()
                        LockService.stop(context)
                        screen = Screen.Done
                        refresh()
                    },
                )
                Screen.Welcome -> WelcomeScreen(onStart = { screen = Screen.FirstGoal })
                Screen.FirstGoal -> GoalScreen(profile) {
                    store.profile = it
                    refresh()
                    screen = Screen.FirstPermissions
                }
                Screen.FirstPermissions -> PermissionsScreen(permissions, ::refresh) { screen = Screen.FirstApps }
                Screen.FirstApps -> PickerScreen(
                    title = stringResource(R.string.picker_title),
                    help = stringResource(R.string.picker_help),
                    apps = apps,
                    chosen = allowed,
                    onChange = { store.allowedApps = it; refresh() },
                    onDone = { store.onboarded = true; screen = Screen.Home },
                )
                Screen.Home -> HomeScreen(
                    profile = profile,
                    progress = Progress(
                        studiedToday = today.studied,
                        daysWithoutPass = Rules.daysWithoutPass(store.today(), store::day),
                        daysToExam = Rules.daysUntil(profile.examDay, store.today()),
                    ),
                    allowedNames = chosen(allowed).joinToString { it.label },
                    emergencyNames = chosen(emergency).joinToString { it.label },
                    ready = permissions.canLock,
                    onGoal = { screen = Screen.Goal },
                    onApps = { screen = Screen.Apps },
                    onEmergency = { screen = Screen.Emergency },
                    onPermissions = { screen = Screen.Permissions },
                    onLock = { minutes ->
                        store.startSession(minutes)
                        LockService.start(context)
                        refresh()
                    },
                )
                Screen.Goal -> GoalScreen(profile) {
                    store.profile = it
                    refresh()
                    screen = Screen.Home
                }
                Screen.Permissions -> PermissionsScreen(permissions, ::refresh) { screen = Screen.Home }
                Screen.Apps -> PickerScreen(
                    title = stringResource(R.string.picker_title),
                    help = stringResource(R.string.picker_help),
                    apps = apps,
                    chosen = allowed,
                    onChange = { store.allowedApps = it; refresh() },
                    onDone = { screen = Screen.Home },
                )
                Screen.Emergency -> PickerScreen(
                    title = stringResource(R.string.emergency_apps),
                    help = stringResource(R.string.emergency_help),
                    apps = apps,
                    chosen = emergency,
                    onChange = { store.emergencyApps = it; refresh() },
                    onDone = { screen = Screen.Home },
                )
                Screen.Pass -> PassScreen(
                    apps = chosen(emergency),
                    passesLeft = Rules.passesLeft(today),
                    onUse = { app ->
                        store.usePass(app.packageName)
                        screen = Screen.Home
                        refresh()
                        context.packageManager.getLaunchIntentForPackage(app.packageName)?.let(context::startActivity)
                    },
                    onCancel = { screen = Screen.Home },
                )
                Screen.Done -> DoneScreen(today.studied) { screen = Screen.Home }
            }
        }
    }
}
