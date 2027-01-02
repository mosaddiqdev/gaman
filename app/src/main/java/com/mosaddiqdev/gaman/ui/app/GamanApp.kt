package com.mosaddiqdev.gaman.ui.app

import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CancellationException
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.core.Due
import com.mosaddiqdev.gaman.core.Plan
import com.mosaddiqdev.gaman.core.Rules
import com.mosaddiqdev.gaman.core.Schedule
import com.mosaddiqdev.gaman.core.Timing
import com.mosaddiqdev.gaman.data.*
import com.mosaddiqdev.gaman.lock.AdminReceiver
import com.mosaddiqdev.gaman.lock.Blocklist
import com.mosaddiqdev.gaman.lock.LockService
import com.mosaddiqdev.gaman.lock.Scheduler
import com.mosaddiqdev.gaman.ui.components.AppFrame
import com.mosaddiqdev.gaman.ui.components.clockTime
import com.mosaddiqdev.gaman.ui.components.copyText
import com.mosaddiqdev.gaman.ui.components.openAppInfo
import com.mosaddiqdev.gaman.ui.components.openSettings
import com.mosaddiqdev.gaman.ui.components.share
import com.mosaddiqdev.gaman.ui.screens.friend.*
import com.mosaddiqdev.gaman.ui.screens.home.*
import com.mosaddiqdev.gaman.ui.screens.lock.*
import com.mosaddiqdev.gaman.ui.screens.settings.*
import com.mosaddiqdev.gaman.ui.screens.setup.*
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class Screen {
    Welcome, Username, FirstPermissions,
    Home, Sessions, SessionCode, EditSession, SessionApps, Offline,
    Settings, EditName, Goal, Permissions, Apps, Emergency, OfflineGuide,
    Pass, Done,
    ClaimName, Recovery, Recover, Friends, Ask, AskApps, UnlockCode, EmergencyCode, RemoveHolder, Accepted,
}

// Screens that only mean something while a session is running.
private val sessionOnly = listOf(Screen.Pass, Screen.Ask, Screen.AskApps, Screen.UnlockCode)

/** What to draw for [screen]. Null is the running session itself. */
internal fun shownScreen(screen: Screen, running: Boolean): Screen? = when {
    !running -> if (screen in sessionOnly) Screen.Home else screen
    // The key holder can be looked up during a session too.
    screen in sessionOnly || screen == Screen.Friends -> screen
    else -> null
}

private fun parentOf(screen: Screen) = when (screen) {
    Screen.SessionCode, Screen.EditSession -> Screen.Sessions
    Screen.Recover -> Screen.Username
    Screen.Recovery -> Screen.Settings
    Screen.SessionApps -> Screen.EditSession
    Screen.AskApps -> Screen.Ask
    Screen.EmergencyCode -> Screen.Settings
    Screen.RemoveHolder -> Screen.Friends
    Screen.EditName, Screen.Goal, Screen.Permissions, Screen.Emergency, Screen.OfflineGuide -> Screen.Settings
    Screen.Username -> Screen.Welcome
    Screen.FirstPermissions -> Screen.Username
    else -> Screen.Home
}

/** How far in the app a screen is. Going deeper slides forward, coming back slides back. */
private fun depthOf(screen: Screen?) = when (screen) {
    null, Screen.Home, Screen.Welcome, Screen.Accepted -> 0
    Screen.Username, Screen.Settings, Screen.Sessions, Screen.Apps, Screen.Pass, Screen.Ask, Screen.Friends,
    Screen.ClaimName, Screen.Offline, Screen.Done, Screen.Permissions -> 1
    Screen.Recovery, Screen.Recover, Screen.FirstPermissions, Screen.SessionCode, Screen.EditSession, Screen.EditName,
    Screen.Goal, Screen.Emergency, Screen.EmergencyCode, Screen.OfflineGuide, Screen.AskApps, Screen.RemoveHolder,
    Screen.UnlockCode -> 2
    Screen.SessionApps -> 3
}

private val onboarding = setOf(Screen.Welcome, Screen.Username, Screen.Recover, Screen.Recovery, Screen.FirstPermissions)

@Composable
fun GamanApp(passRequested: Boolean, onPassRequestHandled: () -> Unit) {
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
    // A timed session waiting for the key holder's code before it can be changed.
    var gated by rememberSaveable { mutableStateOf<String?>(null) }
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
    var failedReason by remember { mutableStateOf<String?>(null) }
    // Where to go once the recovery code has been seen.
    var afterRecovery by rememberSaveable { mutableStateOf(Screen.Home) }
    var ownedName by rememberSaveable { mutableStateOf("") }
    var ask by rememberSaveable { mutableStateOf<AskDraft?>(null) }
    var waiting by remember { mutableStateOf(friends.pending != null) }
    LaunchedEffect(screen) { error = null }

    fun message(failure: Throwable) = context.getString(
        when ((failure as? Refused)?.reason) {
            null -> R.string.no_internet
            "name_taken" -> R.string.name_taken
            "wrong_code" -> R.string.wrong_code
            "wrong_recovery" -> R.string.wrong_recovery
            "has_holder" -> R.string.has_holder
            "no_holder" -> R.string.lost_holder
            else -> R.string.went_wrong
        },
    )

    /** Says so, once, when a friend has just accepted. It waits for a calm screen. */
    fun announce() {
        if (friends.news && !session.running && (screen == Screen.Home || screen == Screen.Friends)) {
            friends.news = false
            screen = Screen.Accepted
        }
    }

    fun refresh() {
        // Starts anything due and keeps the next alarm set.
        Scheduler.sync(context)
        session = store.session()
        permissions = Permissions.read(context)
        version++
        announce()
    }

    /** Runs a server call off the main thread, then reads everything again. */
    fun online(work: () -> Unit, then: () -> Unit = {}) {
        busy = true
        error = null
        val asked = screen
        scope.launch {
            val failure = withContext(Dispatchers.IO) { runCatching(work).exceptionOrNull() }
            busy = false
            failedReason = (failure as? Refused)?.reason
            val still = screen == asked
            if (failure != null && still) error = message(failure)
            refresh()
            if (failure == null && still) then()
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
    LaunchedEffect(screen) { announce() }
    LaunchedEffect(passRequested) {
        if (passRequested) {
            screen = Screen.Pass
            onPassRequestHandled()
        }
    }

    val allowed = remember(version) { store.allowedApps }
    val allowedNotify = remember(version) { store.allowedNotify }
    val emergency = remember(version) { store.emergencyApps }
    val profile = remember(version) { store.profile }
    val today = remember(version) { store.day() }
    val holder = remember(version) { friends.holder }
    val lost = remember(version) { friends.lost }
    val leaving = holder?.removalAt?.let {
        stringResource(R.string.leaves_at, DateUtils.formatDateTime(context, it * 1000, DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_TIME))
    }
    val plans = remember(version) { store.plans }
    val lengthPlans = plans.filter { it.timing is Timing.Length }
    val picked = lengthPlans.firstOrNull { it.id == selected }
    val progress = remember(version) {
        val day = store.today()
        Progress(
            studiedToday = today.studied,
            week = (0..6).map { store.day(day - 6 + it).studied },
            daysWithoutPass = Rules.daysWithoutPass(day, store::day),
            daysToExam = Rules.daysUntil(profile.examDay, day),
        )
    }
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
    val homeNotify = picked?.notifyApps ?: allowedNotify
    fun lock() {
        // Nobody is locked with no one to let them out.
        if (friends.holder == null) {
            screen = Screen.Home
            refresh()
            return
        }
        store.startSession(homeName, homeApps, homeMinutes * 60_000L, notify = homeNotify)
        screen = Screen.Home
        refresh()
    }
    val next = remember(version) { Schedule.next(plans, LocalDateTime.now()) }
    val nextText = next?.takeIf { holder != null }?.let {
        stringResource(
            R.string.next_session,
            it.plan.name,
            it.start.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
            clockTime(context, it.start.hour * 60 + it.start.minute),
        )
    }

    val shown = shownScreen(screen, session.running)
    fun afterClaim(target: Screen) {
        if (friends.recoveryShown) {
            screen = target
        } else {
            afterRecovery = target
            screen = Screen.Recovery
        }
    }
    fun back() {
        // With nothing saved there is no list to go back to.
        screen = when {
            screen == Screen.EditSession && plans.isEmpty() -> Screen.Home
            screen == Screen.Recovery -> afterRecovery
            // Past onboarding there is no name step to return to.
            screen == Screen.Recover && store.onboarded -> Screen.Home
            else -> parentOf(screen)
        }
    }
    /**
     * For a screen with nothing left to show. The one animating away is still drawn, and
     * must not override where the app is already going.
     */
    fun leaveFor(destination: Screen, from: Screen?) {
        if (screen == from) screen = destination
    }
    // Predictive back: while the edge swipe is held, the screen shrinks and rounds off like the
    // system's own; letting go commits, and a swipe back to the edge cancels.
    val gesture = remember { Animatable(0f) }
    PredictiveBackHandler(enabled = shown != null && shown !in listOf(Screen.Home, Screen.Welcome)) { events ->
        try {
            events.collect { gesture.snapTo(it.progress) }
            back()
        } catch (e: CancellationException) {
            // The swipe was called off.
        }
        scope.launch { gesture.animateTo(0f, tween(160)) }
    }

    // Material "shared axis": a short slide with a fade. Off when the phone has animations off.
    val slide = with(androidx.compose.ui.platform.LocalDensity.current) { 30.dp.roundToPx() }
    val still = remember {
        android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    AppFrame {
        AnimatedContent(
            modifier = Modifier.graphicsLayer {
                val p = gesture.value
                scaleX = 1f - 0.08f * p
                scaleY = 1f - 0.08f * p
                shape = RoundedCornerShape((28 * p).dp)
                clip = p > 0f
            },
            targetState = shown,
            transitionSpec = {
                val from = initialState
                val to = targetState
                val deeper = depthOf(to) > depthOf(from)
                val shallower = depthOf(to) < depthOf(from)
                val inOnboarding = from in onboarding && to in onboarding
                when {
                    still -> EnterTransition.None togetherWith ExitTransition.None
                    // Moving through a layer apart from the stack, such as a session starting: fade through.
                    !deeper && !shallower || (to == Screen.Home && from in onboarding) ->
                        (fadeIn(tween(210, delayMillis = 90)) + scaleIn(tween(300, easing = FastOutSlowInEasing), initialScale = 0.94f)) togetherWith
                            fadeOut(tween(90))
                    deeper || inOnboarding ->
                        (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { slide } + fadeIn(tween(210, delayMillis = 90))) togetherWith
                            (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -slide } + fadeOut(tween(90)))
                    else ->
                        (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { -slide } + fadeIn(tween(210, delayMillis = 90))) togetherWith
                            (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { slide } + fadeOut(tween(90)))
                }
            },
            label = "screen",
        ) { target ->
            when (target) {
                null -> LockedScreen(
                    session = session,
                    apps = chosen(session.apps + session.grantApps),
                    passesLeft = Rules.passesLeft(today),
                    canPass = emergency.isNotEmpty(),
                    holder = holder?.name,
                    waiting = waiting,
                    declined = friends.declined,
                    onAsk = {
                        // Settings and the like can't be asked for, so they aren't offered first.
                        ask = AskDraft.start(
                            store.lastBlocked?.takeIf { last -> last !in session.apps && apps.orEmpty().any { it.packageName == last } },
                        )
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
                    onOwn = if (failedReason == "name_taken") { name -> ownedName = name; screen = Screen.Recover } else null,
                    onBack = ::back,
                    onSkip = { screen = Screen.FirstPermissions },
                    onClaim = { name ->
                        online({ friends.claim(name); store.username = name }) {
                            afterClaim(Screen.FirstPermissions)
                        }
                    },
                )
                Screen.FirstPermissions -> PermissionsScreen(permissions, R.string.next, ::back) {
                    store.onboarded = true
                    screen = Screen.Home
                }
                Screen.Home -> HomeScreen(
                    lengthPlans = lengthPlans,
                    selected = lengthPlans.indexOfFirst { it.id == picked?.id }.let { if (it < 0) 0 else it + 1 },
                    onSelect = { index ->
                        slid = null
                        selected = if (index == 0) null else lengthPlans[index - 1].id
                    },
                    onSessions = {
                        if (plans.isEmpty()) {
                            edit(Plan(UUID.randomUUID().toString(), "", allowed, Timing.Length(homeMinutes)))
                        } else {
                            screen = Screen.Sessions
                        }
                    },
                    minutes = homeMinutes,
                    onMinutes = { if (picked == null) quickMinutes = it else slid = it },
                    endsAt = DateFormat.getTimeFormat(context).format(Date(System.currentTimeMillis() + homeMinutes * 60_000L)),
                    nextText = nextText,
                    apps = chosen(homeApps),
                    onApps = { if (picked != null) edit(picked) else screen = Screen.Apps },
                    holder = holder?.name,
                    lost = lost,
                    paused = plans.filter { it.timing is Timing.Range }.map { it.name },
                    onKeyHolder = { screen = if (friends.claimed == null) Screen.ClaimName else Screen.Friends },
                    ready = permissions.canLock,
                    onPermissions = { screen = Screen.Permissions },
                    profile = profile,
                    progress = progress,
                    onSettings = { screen = Screen.Settings },
                    onLock = { if (store.offlineGuideSeen) lock() else screen = Screen.Offline },
                )
                Screen.Sessions -> SessionsScreen(
                    plans = plans,
                    nextId = next?.plan?.id.takeIf { holder != null },
                    onBack = ::back,
                    onOpen = { plan ->
                        // With a key holder, changing a timed session needs their code, so it can't be dodged.
                        if (plan.timing is Timing.Range && holder != null) {
                            gated = plan.id
                            screen = Screen.SessionCode
                        } else {
                            edit(plan)
                        }
                    },
                    onNew = { edit(Plan(UUID.randomUUID().toString(), "", allowed, Timing.Length(45))) },
                )
                Screen.SessionCode -> {
                    val plan = plans.firstOrNull { it.id == gated }
                    if (holder == null || plan == null) {
                        LaunchedEffect(Unit) { leaveFor(Screen.Sessions, target) }
                    } else {
                        CodeScreen(
                            title = stringResource(R.string.edit_session),
                            holder = holder.name,
                            help = stringResource(R.string.session_code_help),
                            action = stringResource(R.string.next),
                            error = error,
                            busy = busy,
                            onSubmit = { code ->
                                if (store.tryCode(holder.secret, code)) {
                                    gated = null
                                    edit(plan)
                                } else {
                                    val wait = store.codeWait
                                    error = if (wait > 0) context.getString(R.string.code_wait, Rules.clock(wait)) else context.getString(R.string.wrong_code)
                                }
                            },
                            onBack = ::back,
                        )
                    }
                }
                Screen.EditSession, Screen.SessionApps -> {
                    val editing = draft?.let(Plans::decode)
                    if (editing == null) {
                        LaunchedEffect(Unit) { leaveFor(Screen.Sessions, target) }
                    } else if (target == Screen.SessionApps) {
                        PickerScreen(
                            title = stringResource(R.string.stays_open),
                            help = stringResource(R.string.picker_help),
                            apps = apps,
                            chosen = editing.apps,
                            locked = lockedApp,
                            notify = editing.notifyApps,
                            onNotify = { draft = Plans.encode(editing.copy(notify = it)) },
                            onChange = { draft = Plans.encode(editing.withApps(it)) },
                            onBack = ::back,
                            onDone = { screen = Screen.EditSession },
                        )
                    } else {
                        EditSessionScreen(
                            draft = editing,
                            others = plans.filter { it.id != editing.id },
                            isNew = plans.none { it.id == editing.id },
                            locksNow = { run ->
                                val left = java.time.Duration.between(LocalDateTime.now(), run.end).toMillis()
                                Schedule.due(run.key, store.skipped, store.missed, holder != null, left, permissions.canLock) == Due.Lock
                            },
                            appNames = names(editing.apps),
                            onChange = { draft = Plans.encode(it) },
                            onApps = { screen = Screen.SessionApps },
                            onBack = ::back,
                            onSave = { saved ->
                                savePlans(plans.filter { it.id != saved.id } + saved)
                                if (saved.timing is Timing.Length) {
                                    selected = saved.id
                                    slid = null
                                } else if (selected == saved.id) {
                                    selected = null
                                    slid = null
                                }
                                screen = Screen.Home
                            },
                            onDelete = {
                                if (selected == editing.id) {
                                    selected = null
                                    slid = null
                                }
                                savePlans(plans.filter { it.id != editing.id })
                                screen = Screen.Sessions
                            },
                        )
                    }
                }
                Screen.Offline -> OfflineScreen(
                    onBack = { screen = Screen.Home },
                    onLock = { store.offlineGuideSeen = true; lock() },
                    onSkip = { store.offlineGuideSeen = true; lock() },
                )
                Screen.OfflineGuide -> OfflineScreen(onBack = ::back, onLock = null, onSkip = { screen = Screen.Settings })
                Screen.Settings -> SettingsScreen(
                    username = store.username,
                    holder = holder?.name,
                    leaving = leaving,
                    uninstallBlocked = permissions.uninstallBlocked,
                    missingPermissions = listOf(
                        permissions.usageAccess,
                        permissions.overlay,
                        permissions.alarms,
                        permissions.notifications,
                        permissions.notificationAccess,
                        permissions.unrestrictedBattery,
                    ).count { !it },
                    emergencyNames = names(emergency),
                    exam = profile.exam,
                    onBack = ::back,
                    onPrivacy = { context.openSettings(Intent(Intent.ACTION_VIEW, Uri.parse(Friends.SITE + "privacy.html"))) },
                    onName = { screen = Screen.EditName },
                    onPermissions = { screen = Screen.Permissions },
                    onUninstallBlock = {
                        if (permissions.uninstallBlocked) {
                            // Not while locked, or the app could be removed to get out.
                            if (!store.session().running) {
                                AdminReceiver.turnOff(context)
                                refresh()
                            }
                        } else {
                            context.openSettings(AdminReceiver.request(context))
                        }
                    },
                    onOffline = { screen = Screen.OfflineGuide },
                    // With no holder nothing can be locked, so there is no one to ask.
                    onEmergency = { screen = if (holder == null) Screen.Emergency else Screen.EmergencyCode },
                    onFriends = { screen = if (friends.claimed == null) Screen.ClaimName else Screen.Friends },
                    onGoal = { screen = Screen.Goal },
                    onRecovery = {
                        afterRecovery = Screen.Settings
                        if (friends.claimed == null) {
                            screen = Screen.ClaimName
                        } else {
                            online({ friends.ensureRecovery() }) { screen = Screen.Recovery }
                        }
                    },
                )
                Screen.EditName -> UsernameScreen(
                    initial = store.username,
                    busy = busy,
                    error = error,
                    onOwn = if (failedReason == "name_taken") { name -> ownedName = name; screen = Screen.Recover } else null,
                    onBack = ::back,
                    onClaim = { name ->
                        online({ friends.claim(name); store.username = name }) {
                            afterClaim(Screen.Settings)
                        }
                    },
                )
                Screen.ClaimName -> UsernameScreen(
                    initial = store.username,
                    busy = busy,
                    error = error,
                    onOwn = if (failedReason == "name_taken") { name -> ownedName = name; screen = Screen.Recover } else null,
                    onBack = ::back,
                    onClaim = { name ->
                        online({ friends.claim(name); store.username = name; friends.refresh() }) {
                            afterClaim(Screen.Friends)
                        }
                    },
                )
                Screen.Recovery -> RecoveryScreen(
                    code = friends.recoveryText.orEmpty(),
                    onShare = { friends.recoveryText?.let { context.share(context.getString(R.string.recovery_text, store.username, it)) } },
                    onDone = {
                        friends.recoveryShown = true
                        screen = afterRecovery
                    },
                    onBack = { screen = afterRecovery },
                )
                Screen.Recover -> RecoverScreen(
                    name = ownedName,
                    busy = busy,
                    error = error,
                    onBack = ::back,
                    onSubmit = { code ->
                        online({ friends.recover(ownedName, code); store.username = ownedName }) {
                            screen = if (store.onboarded) Screen.Home else Screen.FirstPermissions
                        }
                    },
                )
                Screen.Friends -> if (holder != null) {
                    KeyHolderScreen(
                        holder = holder.name,
                        leaving = leaving,
                        running = session.running,
                        onBack = ::back,
                        onChange = { screen = Screen.RemoveHolder },
                    )
                } else {
                    var link by remember { mutableStateOf(friends.savedInvite) }
                    var attempt by remember { mutableIntStateOf(0) }
                    LaunchedEffect(attempt) {
                        if (link == null) {
                            error = null
                            withContext(Dispatchers.IO) { runCatching { friends.inviteLink() } }
                                .onSuccess { link = it }
                                .onFailure { error = message(it) }
                        }
                    }
                    // Looks for the friend every few seconds, only while this screen is in front.
                    LifecycleResumeEffect(Unit) {
                        val job = scope.launch {
                            while (true) {
                                delay(4_000)
                                withContext(Dispatchers.IO) { runCatching { friends.refresh() } }
                                if (friends.holder != null) refresh()
                            }
                        }
                        onPauseOrDispose { job.cancel() }
                    }
                    ChooseHolderScreen(
                        link = link,
                        error = error,
                        onBack = ::back,
                        onShare = { link?.let { context.share(context.getString(R.string.invite_text, it)) } },
                        onCopy = { link?.let { context.copyText(it) } },
                        onRetry = { attempt++ },
                    )
                }
                Screen.Accepted -> if (holder == null) {
                    LaunchedEffect(Unit) { leaveFor(Screen.Home, target) }
                } else {
                    AcceptedScreen(
                        holder = holder.name,
                        onStart = {
                            screen = Screen.Home
                            when {
                                !permissions.canLock -> screen = Screen.Permissions
                                store.offlineGuideSeen -> lock()
                                else -> screen = Screen.Offline
                            }
                        },
                        onHome = { screen = Screen.Home },
                    )
                }
                Screen.Ask, Screen.AskApps -> {
                    val current = ask
                    if (current == null || holder == null) {
                        LaunchedEffect(Unit) { leaveFor(Screen.Home, target) }
                    } else if (target == Screen.AskApps) {
                        PickerScreen(
                            title = stringResource(R.string.choose_apps),
                            help = stringResource(R.string.ask_apps_help),
                            apps = apps?.filterNot { it.packageName in session.apps },
                            chosen = current.apps.toSet(),
                            locked = null,
                            onChange = { ask = current.copy(apps = ArrayList(it), everything = false) },
                            onBack = ::back,
                            onDone = { screen = Screen.Ask },
                        )
                    } else {
                        AskScreen(
                            holder = holder.name,
                            draft = current,
                            lastBlocked = chosen(setOfNotNull(store.lastBlocked))
                                .firstOrNull { it.packageName !in session.apps }
                                ?.let { it.packageName to it.label },
                            chosenNames = names(current.apps.toSet()),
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
                                val asked = if (current.everything) emptySet() else current.apps.toSet()
                                online({
                                    friends.send(
                                        apps = asked,
                                        names = chosen(asked).map { it.label },
                                        everything = current.everything,
                                        minutes = current.minutes,
                                        from = current.from.takeIf { current.time == AskDraft.RANGE },
                                        reason = current.reason.trim(),
                                    )
                                }) {
                                    waiting = true
                                    screen = Screen.Home
                                }
                            },
                            onBack = { screen = Screen.Home },
                        )
                    }
                }
                Screen.UnlockCode, Screen.EmergencyCode, Screen.RemoveHolder -> {
                    if (holder == null) {
                        LaunchedEffect(Unit) { leaveFor(Screen.Home, target) }
                    } else {
                        fun refused() {
                            val wait = store.codeWait
                            error = if (wait > 0) context.getString(R.string.code_wait, Rules.clock(wait)) else context.getString(R.string.wrong_code)
                        }
                        when (target) {
                            Screen.UnlockCode -> CodeScreen(
                                title = stringResource(R.string.unlock),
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
                                onBack = { screen = Screen.Home },
                            )
                            Screen.EmergencyCode -> CodeScreen(
                                title = stringResource(R.string.emergency_apps),
                                holder = holder.name,
                                help = stringResource(R.string.code_help),
                                action = stringResource(R.string.next),
                                error = error,
                                busy = busy,
                                onSubmit = { code ->
                                    if (store.tryCode(holder.secret, code)) screen = Screen.Emergency else refused()
                                },
                                onBack = ::back,
                            )
                            else -> CodeScreen(
                                title = stringResource(R.string.change_holder),
                                holder = holder.name,
                                help = stringResource(R.string.remove_explain),
                                action = stringResource(R.string.remove_now),
                                error = error,
                                busy = busy,
                                // On to choosing the next one.
                                onSubmit = { code ->
                                    if (store.codeWait > 0) {
                                        refused()
                                    } else {
                                        online({
                                            try {
                                                friends.remove(code)
                                            } catch (e: Refused) {
                                                if (e.reason == "wrong_code") store.codeMissed()
                                                throw e
                                            }
                                        }) { screen = Screen.Friends }
                                    }
                                },
                                onBack = ::back,
                                other = stringResource(if (holder.removalAt == null) R.string.remove_later else R.string.keep_holder),
                                onOther = {
                                    online({
                                        if (holder.removalAt == null) friends.requestRemoval() else friends.cancelRemoval()
                                    }) { screen = Screen.Friends }
                                },
                            )
                        }
                    }
                }
                Screen.Goal -> GoalScreen(profile, onBack = ::back) {
                    store.profile = it
                    refresh()
                    screen = Screen.Settings
                }
                Screen.Permissions -> PermissionsScreen(permissions, R.string.done, ::back) { screen = Screen.Home }
                Screen.Apps -> PickerScreen(
                    title = stringResource(R.string.stays_open),
                    help = stringResource(R.string.picker_help),
                    apps = apps,
                    chosen = allowed,
                    locked = lockedApp,
                    notify = allowedNotify,
                    onNotify = { store.allowedNotify = it; refresh() },
                    onChange = { new ->
                        // A newly allowed app brings its notifications; a removed one takes them away.
                        store.allowedNotify = allowedNotify.intersect(new) + (new - allowed)
                        store.allowedApps = new
                        refresh()
                    },
                    onBack = ::back,
                    onDone = { screen = Screen.Home },
                )
                Screen.Emergency -> PickerScreen(
                    title = stringResource(R.string.emergency_apps),
                    help = stringResource(R.string.emergency_help),
                    apps = apps,
                    chosen = emergency,
                    locked = lockedApp,
                    onChange = { store.emergencyApps = it; refresh() },
                    onBack = ::back,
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
                Screen.Done -> DoneScreen(store.lastSummary, profile, progress) { screen = Screen.Home }
            }
        }
    }
}
