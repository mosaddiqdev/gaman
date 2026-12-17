package com.mosaddiqdev.studylock.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Plan
import com.mosaddiqdev.studylock.core.Schedule
import com.mosaddiqdev.studylock.core.Timing
import com.mosaddiqdev.studylock.core.Rules
import com.mosaddiqdev.studylock.data.AppInfo
import com.mosaddiqdev.studylock.data.Permissions
import com.mosaddiqdev.studylock.data.Plans
import com.mosaddiqdev.studylock.data.Store
import com.mosaddiqdev.studylock.data.installedApps
import com.mosaddiqdev.studylock.lock.AdminReceiver
import com.mosaddiqdev.studylock.lock.Blocklist
import com.mosaddiqdev.studylock.lock.LockService
import com.mosaddiqdev.studylock.lock.Scheduler
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class Screen {
    Welcome, Username, FirstPermissions,
    Home, Sessions, EditSession, SessionApps, Offline,
    Settings, EditName, Goal, Permissions, Apps, Emergency, OfflineGuide,
    Pass, Done,
}

private fun parentOf(screen: Screen) = when (screen) {
    Screen.EditSession -> Screen.Sessions
    Screen.SessionApps -> Screen.EditSession
    Screen.EditName, Screen.Goal, Screen.Permissions, Screen.Emergency, Screen.OfflineGuide -> Screen.Settings
    Screen.Username -> Screen.Welcome
    Screen.FirstPermissions -> Screen.Username
    else -> Screen.Home
}

@Composable
fun StudyLockApp(passRequested: Boolean, onPassRequestHandled: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var screen by rememberSaveable { mutableStateOf(if (store.onboarded) Screen.Home else Screen.Welcome) }
    var permissions by remember { mutableStateOf(Permissions.read(context)) }
    // Bumped whenever saved data may have changed, so it is read again.
    var version by remember { mutableIntStateOf(0) }
    var session by remember { mutableStateOf(store.session()) }
    // The saved session shown on Home, or null for a quick one.
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var quickMinutes by rememberSaveable { mutableIntStateOf(45) }
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    // A length slid on Home for this run only, over the saved session's own.
    var slid by rememberSaveable { mutableStateOf<Int?>(null) }
    // Settings is listed apart, because it can never be chosen.
    var lockedApp by remember { mutableStateOf<AppInfo?>(null) }
    val apps by produceState<List<AppInfo>?>(initialValue = null) {
        // Reading names and icons is slow on some phones, so keep it off the main thread.
        value = withContext(Dispatchers.IO) {
            val locked = Blocklist.settingsPackages(context)
            val all = installedApps(context)
            lockedApp = all.firstOrNull { it.packageName in locked }
            all.filterNot { it.packageName in locked }
        }
    }

    fun refresh() {
        // Starts anything due and keeps the next alarm set.
        Scheduler.sync(context)
        session = store.session()
        permissions = Permissions.read(context)
        version++
    }

    // Permissions are changed in system Settings, so read them again on return.
    LifecycleResumeEffect(Unit) {
        refresh()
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
            // A scheduled session may have started while the app was open.
            if (!session.running && now.running) version++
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
    val plans = remember(version) { store.plans }
    val plan = plans.firstOrNull { it.id == selected }
    val picked = plan?.takeIf { it.timing is Timing.Length }
    fun chosen(packages: Set<String>) = apps.orEmpty().filter { it.packageName in packages }
    fun names(packages: Set<String>) = chosen(packages).joinToString { it.label }
    fun savePlans(changed: List<Plan>) {
        store.plans = changed
        refresh()
    }
    fun edit(plan: Plan) {
        draft = Plans.encode(plan)
        screen = Screen.EditSession
    }

    val quickName = stringResource(R.string.quick_session)
    val homeName = picked?.name ?: quickName
    val homeMinutes = slid ?: (picked?.timing as? Timing.Length)?.minutes ?: quickMinutes
    val homeApps = picked?.apps ?: allowed
    fun lock() {
        store.startSession(homeName, homeApps, homeMinutes * 60_000L)
        screen = Screen.Home
        refresh()
    }
    val next = remember(version) { Schedule.next(plans, LocalDateTime.now()) }
    val nextText = next?.let {
        stringResource(
            R.string.next_session,
            it.plan.name,
            it.start.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            clockTime(context, it.start.hour * 60 + it.start.minute),
        )
    }

    val shown = when {
        !session.running -> if (screen == Screen.Pass) Screen.Home else screen
        screen == Screen.Pass -> Screen.Pass
        else -> null // the running session
    }
    BackHandler(enabled = shown != null && shown !in listOf(Screen.Home, Screen.Welcome)) {
        // With nothing saved there is no list to go back to.
        screen = if (screen == Screen.EditSession && plans.isEmpty()) Screen.Home else parentOf(screen)
    }

    AppFrame {
        AnimatedContent(
            targetState = shown,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "screen",
        ) { target ->
            when (target) {
                null -> RunningScreen(
                    session = session,
                    apps = chosen(session.apps),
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
                Screen.Welcome -> WelcomeScreen(onStart = { screen = Screen.Username })
                Screen.Username -> UsernameScreen(store.username) {
                    store.username = it
                    screen = Screen.FirstPermissions
                }
                Screen.FirstPermissions -> PermissionsScreen(permissions, R.string.next) {
                    store.onboarded = true
                    screen = Screen.Home
                }
                Screen.Home -> HomeScreen(
                    sessionName = homeName,
                    minutes = homeMinutes,
                    onMinutes = { if (picked == null) quickMinutes = it else slid = it },
                    profile = profile,
                    progress = Progress(
                        studiedToday = today.studied,
                        daysWithoutPass = Rules.daysWithoutPass(store.today(), store::day),
                        daysToExam = Rules.daysUntil(profile.examDay, store.today()),
                    ),
                    allowedCount = chosen(homeApps).size,
                    allowedNames = names(homeApps),
                    nextScheduled = nextText,
                    ready = permissions.canLock,
                    onSessions = {
                        if (plans.isEmpty()) {
                            edit(Plan(UUID.randomUUID().toString(), "", allowed, Timing.Length(homeMinutes)))
                        } else {
                            screen = Screen.Sessions
                        }
                    },
                    onApps = {
                        if (picked != null) {
                            edit(picked)
                        } else {
                            screen = Screen.Apps
                        }
                    },
                    onSettings = { screen = Screen.Settings },
                    onPermissions = { screen = Screen.Permissions },
                    onLock = {
                        if (store.offlineGuideSeen) {
                            lock()
                        } else {
                            screen = Screen.Offline
                        }
                    },
                )
                Screen.Sessions -> SessionsScreen(
                    plans = plans,
                    selected = picked?.id,
                    onQuick = { selected = null; slid = null; screen = Screen.Home },
                    onOpen = ::edit,
                    onUse = { selected = it.id; slid = null; screen = Screen.Home },
                    onNew = { edit(Plan(UUID.randomUUID().toString(), "", allowed, Timing.Length(45))) },
                )
                Screen.EditSession, Screen.SessionApps -> {
                    val editing = draft?.let(Plans::decode)
                    if (editing == null) {
                        LaunchedEffect(Unit) { screen = Screen.Sessions }
                    } else if (target == Screen.SessionApps) {
                        PickerScreen(
                            title = stringResource(R.string.picker_title),
                            help = stringResource(R.string.picker_help),
                            apps = apps,
                            chosen = editing.apps,
                            locked = lockedApp,
                            onChange = { draft = Plans.encode(editing.copy(apps = it)) },
                            onDone = { screen = Screen.EditSession },
                        )
                    } else {
                        EditSessionScreen(
                            draft = editing,
                            others = plans.filter { it.id != editing.id },
                            isNew = plans.none { it.id == editing.id },
                            appNames = names(editing.apps),
                            onChange = { draft = Plans.encode(it) },
                            onApps = { screen = Screen.SessionApps },
                            onSave = { saved ->
                                savePlans(plans.filter { it.id != saved.id } + saved)
                                if (saved.timing is Timing.Length) {
                                    selected = saved.id
                                    slid = null
                                }
                                screen = Screen.Home
                            },
                            onDelete = {
                                savePlans(plans.filter { it.id != editing.id })
                                screen = Screen.Sessions
                            },
                        )
                    }
                }
                Screen.Offline -> OfflineScreen(
                    onLock = { store.offlineGuideSeen = true; lock() },
                    onSkip = { store.offlineGuideSeen = true; lock() },
                )
                Screen.OfflineGuide -> OfflineScreen(onLock = null, onSkip = { screen = Screen.Settings })
                Screen.Settings -> SettingsScreen(
                    username = store.username,
                    uninstallBlocked = permissions.uninstallBlocked,
                    onName = { screen = Screen.EditName },
                    onUninstallBlock = {
                        if (permissions.uninstallBlocked) {
                            AdminReceiver.turnOff(context)
                            refresh()
                        } else {
                            context.openSettings(AdminReceiver.request(context))
                        }
                    },
                    missingPermissions = listOf(
                        permissions.usageAccess,
                        permissions.overlay,
                        permissions.alarms,
                        permissions.notifications,
                        permissions.unrestrictedBattery,
                    ).count { !it },
                    emergencyNames = names(emergency),
                    exam = profile.exam,
                    onPermissions = { screen = Screen.Permissions },
                    onEmergency = { screen = Screen.Emergency },
                    onGoal = { screen = Screen.Goal },
                    onOffline = { screen = Screen.OfflineGuide },
                    onDone = { screen = Screen.Home },
                )
                Screen.EditName -> UsernameScreen(store.username) {
                    store.username = it
                    refresh()
                    screen = Screen.Settings
                }
                Screen.Goal -> GoalScreen(profile) {
                    store.profile = it
                    refresh()
                    screen = Screen.Settings
                }
                Screen.Permissions -> PermissionsScreen(permissions, R.string.done) {
                    screen = Screen.Home
                }
                Screen.Apps -> PickerScreen(
                    title = stringResource(R.string.picker_title),
                    help = stringResource(R.string.picker_help),
                    apps = apps,
                    chosen = allowed,
                    locked = lockedApp,
                    onChange = { store.allowedApps = it; refresh() },
                    onDone = { screen = Screen.Home },
                )
                Screen.Emergency -> PickerScreen(
                    title = stringResource(R.string.emergency_apps),
                    help = stringResource(R.string.emergency_help),
                    apps = apps,
                    chosen = emergency,
                    locked = lockedApp,
                    onChange = { store.emergencyApps = it; refresh() },
                    onDone = { screen = Screen.Settings },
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
                Screen.Done -> DoneScreen(store.lastSummary) { screen = Screen.Home }
            }
        }
    }
}
