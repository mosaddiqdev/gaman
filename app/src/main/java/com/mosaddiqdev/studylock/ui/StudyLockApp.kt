package com.mosaddiqdev.studylock.ui

import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.mosaddiqdev.studylock.data.Friends
import com.mosaddiqdev.studylock.data.Refused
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen {
    Welcome, Username, FirstPermissions,
    Home, Sessions, EditSession, SessionApps, Offline,
    Settings, EditName, Goal, Permissions, Apps, Emergency, OfflineGuide,
    Pass, Done,
    ClaimName, Friends, Ask, AskApps, UnlockCode, EmergencyCode, RemoveHolder,
}

// What can be opened while a session is running.
private val whileRunning = listOf(Screen.Pass, Screen.Ask, Screen.AskApps, Screen.UnlockCode)

private fun parentOf(screen: Screen) = when (screen) {
    Screen.EditSession -> Screen.Sessions
    Screen.SessionApps -> Screen.EditSession
    Screen.AskApps -> Screen.Ask
    Screen.EmergencyCode, Screen.RemoveHolder -> Screen.Settings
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

    val friends = remember { Friends(context) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var ask by rememberSaveable { mutableStateOf<AskDraft?>(null) }
    var waiting by remember { mutableStateOf(friends.pending != null) }
    LaunchedEffect(screen) { error = null }

    fun message(failure: Throwable) = context.getString(
        when ((failure as? Refused)?.reason) {
            null -> R.string.no_internet
            "name_taken" -> R.string.name_taken
            "wrong_code" -> R.string.wrong_code
            "has_holder" -> R.string.has_holder
            "no_holder" -> R.string.lost_holder
            else -> R.string.went_wrong
        },
    )

    fun refresh() {
        // Starts anything due and keeps the next alarm set.
        Scheduler.sync(context)
        session = store.session()
        permissions = Permissions.read(context)
        version++
    }

    /** Runs a server call off the main thread, then reads everything again. */
    fun online(work: () -> Unit, then: () -> Unit = {}) {
        busy = true
        error = null
        scope.launch {
            val failure = withContext(Dispatchers.IO) { runCatching(work).exceptionOrNull() }
            busy = false
            if (failure != null) error = message(failure)
            refresh()
            if (failure == null) then()
        }
    }

    // Permissions are changed in system Settings, so read them again on return.
    LifecycleResumeEffect(Unit) {
        refresh()
        // Quietly catches up: a friend may have accepted or answered.
        val job = scope.launch {
            withContext(Dispatchers.IO) { runCatching { friends.refresh(); friends.poll(store) } }
            refresh()
        }
        onPauseOrDispose { job.cancel() }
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
            waiting = friends.pending != null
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
    val holder = remember(version) { friends.holder }
    val leaving = holder?.removalAt?.let {
        stringResource(R.string.leaves_at, DateUtils.formatDateTime(context, it * 1000, DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_TIME))
    }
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
        !session.running -> if (screen in whileRunning) Screen.Home else screen
        screen in whileRunning -> screen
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
                    apps = chosen(session.apps + session.grantApps),
                    passesLeft = Rules.passesLeft(today),
                    canPass = emergency.isNotEmpty(),
                    holder = holder?.name,
                    waiting = waiting,
                    declined = friends.declined,
                    onAsk = {
                        ask = AskDraft.start(store.lastBlocked?.takeUnless { it in session.apps })
                        friends.declined = false
                        screen = Screen.Ask
                    },
                    onCode = { screen = Screen.UnlockCode },
                    onTell = { context.share(context.getString(R.string.tell_text, Friends.SITE)) },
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
                Screen.Username -> UsernameScreen(
                    initial = store.username,
                    busy = busy,
                    error = error,
                    onSkip = { store.username = it; screen = Screen.FirstPermissions },
                ) { name ->
                    online({ friends.claim(name) }) {
                        store.username = name
                        screen = Screen.FirstPermissions
                    }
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
                    holder = holder?.name,
                    onFriends = { screen = if (friends.claimed == null) Screen.ClaimName else Screen.Friends },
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
                    holder = holder?.name,
                    leaving = leaving,
                    onFriends = { screen = if (friends.claimed == null) Screen.ClaimName else Screen.Friends },
                    onRemoveHolder = { screen = Screen.RemoveHolder },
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
                    onEmergency = { screen = if (holder == null) Screen.Emergency else Screen.EmergencyCode },
                    onGoal = { screen = Screen.Goal },
                    onOffline = { screen = Screen.OfflineGuide },
                    onDone = { screen = Screen.Home },
                )
                Screen.EditName -> UsernameScreen(store.username, busy, error) { name ->
                    online({ friends.claim(name) }) {
                        store.username = name
                        screen = Screen.Settings
                    }
                }
                Screen.ClaimName -> UsernameScreen(store.username, busy, error) { name ->
                    online({ friends.claim(name); friends.refresh() }) {
                        store.username = name
                        screen = Screen.Friends
                    }
                }
                Screen.Friends -> FriendsScreen(
                    holder = holder?.name,
                    leaving = leaving,
                    busy = busy,
                    error = error,
                    onShare = {
                        var link = ""
                        online({ link = friends.inviteLink() }) {
                            context.share(context.getString(R.string.invite_text, link))
                        }
                    },
                    onDone = { screen = Screen.Home },
                )
                Screen.Ask, Screen.AskApps -> {
                    val draft = ask
                    if (draft == null || holder == null) {
                        LaunchedEffect(Unit) { screen = Screen.Home }
                    } else if (target == Screen.AskApps) {
                        PickerScreen(
                            title = stringResource(R.string.picker_title),
                            help = stringResource(R.string.ask_apps_help),
                            apps = apps?.filterNot { it.packageName in session.apps },
                            chosen = draft.apps.toSet(),
                            locked = null,
                            onChange = { ask = draft.copy(apps = ArrayList(it), everything = false) },
                            onDone = { screen = Screen.Ask },
                        )
                    } else {
                        AskScreen(
                            holder = holder.name,
                            draft = draft,
                            lastBlocked = chosen(setOfNotNull(store.lastBlocked))
                                .firstOrNull { it.packageName !in session.apps }
                                ?.let { it.packageName to it.label },
                            chosenNames = names(draft.apps.toSet()),
                            busy = busy,
                            error = error,
                            onChange = { ask = it },
                            onChooseApps = { screen = Screen.AskApps },
                            onRelease = {
                                store.askToEndEarly(Rules.RELEASE_WAIT)
                                screen = Screen.Home
                                refresh()
                            },
                            onSend = {
                                val asked = if (draft.everything) emptySet() else draft.apps.toSet()
                                online({
                                    friends.send(
                                        apps = asked,
                                        names = chosen(asked).map { it.label },
                                        everything = draft.everything,
                                        minutes = draft.minutes,
                                        from = draft.from.takeIf { draft.time == AskDraft.RANGE },
                                        reason = draft.reason.trim(),
                                    )
                                }) {
                                    waiting = true
                                    screen = Screen.Home
                                }
                            },
                            onCancel = { screen = Screen.Home },
                        )
                    }
                }
                Screen.UnlockCode, Screen.EmergencyCode, Screen.RemoveHolder -> {
                    if (holder == null) {
                        LaunchedEffect(Unit) { screen = Screen.Home }
                    } else {
                        fun refused() {
                            val wait = store.codeWait
                            error = if (wait > 0) {
                                context.getString(R.string.code_wait, Rules.clock(wait))
                            } else {
                                context.getString(R.string.wrong_code)
                            }
                        }
                        when (target) {
                            Screen.UnlockCode -> CodeScreen(
                                holder = holder.name,
                                help = stringResource(R.string.code_help),
                                action = stringResource(R.string.unlock),
                                error = error,
                                busy = busy,
                                onSubmit = { code ->
                                    if (store.tryCode(holder.secret, code)) {
                                        store.unlockByCode()
                                        LockService.stop(context)
                                        screen = Screen.Done
                                        refresh()
                                    } else {
                                        refused()
                                    }
                                },
                                onCancel = { screen = Screen.Home },
                            )
                            Screen.EmergencyCode -> CodeScreen(
                                holder = holder.name,
                                help = stringResource(R.string.code_help),
                                action = stringResource(R.string.next),
                                error = error,
                                busy = busy,
                                onSubmit = { code ->
                                    if (store.tryCode(holder.secret, code)) screen = Screen.Emergency else refused()
                                },
                                onCancel = { screen = Screen.Settings },
                            )
                            else -> CodeScreen(
                                holder = holder.name,
                                help = stringResource(R.string.remove_explain),
                                action = stringResource(R.string.remove_now),
                                error = error,
                                busy = busy,
                                onSubmit = { code -> online({ friends.remove(code) }) { screen = Screen.Settings } },
                                onCancel = { screen = Screen.Settings },
                                other = stringResource(
                                    if (holder.removalAt == null) R.string.remove_later else R.string.keep_holder,
                                ),
                                onOther = {
                                    online({
                                        if (holder.removalAt == null) friends.requestRemoval() else friends.cancelRemoval()
                                    }) { screen = Screen.Settings }
                                },
                            )
                        }
                    }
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
                    holder = holder?.name,
                    onUse = { app, reason ->
                        store.usePass(app.packageName, reason.trim())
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

private fun Context.share(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}
