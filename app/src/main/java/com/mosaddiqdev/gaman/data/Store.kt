package com.mosaddiqdev.gaman.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.mosaddiqdev.gaman.core.Code
import com.mosaddiqdev.gaman.core.Plan
import com.mosaddiqdev.gaman.core.Rules
import com.mosaddiqdev.gaman.core.Schedule
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** A moment that changing the phone's clock cannot move, unless the phone also restarts. */
private data class Moment(val elapsed: Long, val clock: Long, val boot: Int)

data class Profile(val exam: String = "", val examDay: Long? = null, val reason: String = "")

/** What the last finished session looked like. */
data class Summary(val name: String, val studied: Long, val start: Long, val end: Long, val passes: Int)

data class SessionState(
    val name: String,
    val apps: Set<String>,
    /** When it ends by the phone's clock, for showing. */
    val endsAt: Long,
    val remaining: Long,
    val length: Long,
    val passApp: String?,
    val passRemaining: Long,
    val endEarlyWait: Long?,
    /** What the key holder has opened for now. */
    /** Apps whose notifications come through; every other notification waits for the end. */
    val notify: Set<String> = emptySet(),
    val grantApps: Set<String> = emptySet(),
    val grantAll: Boolean = false,
    val grantRemaining: Long = 0,
) {
    val running get() = remaining > 0
}

/** Everything is saved on the phone, so the lock never depends on a network. */
class Store(private val context: Context) {
    private val prefs = context.getSharedPreferences("study", Context.MODE_PRIVATE)
    // The app list keeps the file it has used since the first version.
    private val rules = context.getSharedPreferences("rules", Context.MODE_PRIVATE)

    /** The app last kept shut, offered first when asking to unlock. */
    var lastBlocked: String?
        get() = prefs.getString("last_blocked", null)
        set(value) = prefs.edit().putString("last_blocked", value).apply()

    var allowedApps: Set<String>
        get() = rules.getStringSet("allowed_apps", emptySet()).orEmpty().toSet()
        set(value) = rules.edit().putStringSet("allowed_apps", value).apply()

    /** For a quick session: which allowed apps may notify. Until chosen, all of them. */
    var allowedNotify: Set<String>
        get() = rules.getStringSet("allowed_notify", null)?.toSet() ?: allowedApps
        set(value) = rules.edit().putStringSet("allowed_notify", value).apply()

    var emergencyApps: Set<String>
        get() = rules.getStringSet("emergency_apps", emptySet()).orEmpty().toSet()
        set(value) = rules.edit().putStringSet("emergency_apps", value).apply()

    var onboarded: Boolean
        get() = prefs.getBoolean("onboarded", false)
        set(value) = prefs.edit().putBoolean("onboarded", value).apply()

    var username: String
        get() = prefs.getString("username", "").orEmpty()
        set(value) = prefs.edit().putString("username", value).apply()

    var offlineGuideSeen: Boolean
        get() = prefs.getBoolean("offline_seen", false)
        set(value) = prefs.edit().putBoolean("offline_seen", value).apply()

    var plans: List<Plan>
        get() = Plans.decodeAll(prefs.getString("plans", "[]").orEmpty())
        set(value) = prefs.edit().putString("plans", Plans.encodeAll(value)).apply()

    /** A scheduled session that was ended early, so it is not started again. */
    var skipped: String?
        get() = prefs.getString("skipped", null)
        set(value) = prefs.edit().putString("skipped", value).apply()

    /** A scheduled session that did not start for want of a key holder. */
    var missed: String?
        get() = prefs.getString("missed", null)
        set(value) = prefs.edit().putString("missed", value).apply()

    /** The run already warned about for want of permissions, so it is said only once. */
    var unready: String?
        get() = prefs.getString("unready", null)
        set(value) = prefs.edit().putString("unready", value).apply()

    val lastSummary: Summary?
        get() = prefs.getString("last_name", null)?.let {
            Summary(
                name = it,
                studied = prefs.getLong("last_studied", 0),
                start = prefs.getLong("last_start", 0),
                end = prefs.getLong("last_end", 0),
                passes = prefs.getInt("last_passes", 0),
            )
        }

    var profile: Profile
        get() = Profile(
            exam = prefs.getString("exam", "").orEmpty(),
            examDay = prefs.getLong("exam_day", -1).takeIf { it >= 0 },
            reason = prefs.getString("reason", "").orEmpty(),
        )
        set(value) = prefs.edit()
            .putString("exam", value.exam)
            .putLong("exam_day", value.examDay ?: -1)
            .putString("reason", value.reason)
            .apply()

    fun day(day: Long = today()) = Rules.DayRecord(
        studied = prefs.getLong("studied:$day", 0),
        passes = prefs.getInt("passes:$day", 0),
    )

    fun today() = LocalDate.now().toEpochDay()

    // The screen, the lock service and the scheduler all change the session, sometimes at once.

    /** [occurrence] identifies a scheduled run; it is null for one started by hand. */
    fun startSession(name: String, apps: Set<String>, length: Long, occurrence: String? = null, notify: Set<String> = apps) =
        synchronized(LOCK) { begin(name, apps, length, occurrence, notify) }

    private fun begin(name: String, apps: Set<String>, length: Long, occurrence: String?, notify: Set<String>) {
        clearSession()
        val now = now()
        prefs.edit()
            .putMoment("end", now + length)
            .putLong("length", length)
            .putString("name", name)
            .putStringSet("session_apps", apps)
            .putStringSet("session_notify", notify)
            .putLong("started", now.clock)
            .putString("occurrence", occurrence)
            .apply()
    }

    /** Reads the running session, and records it in today's total once it is over. */
    fun session(): SessionState = synchronized(LOCK) { read() }

    private fun read(): SessionState {
        val length = prefs.getLong("length", 0)
        val remaining = if (length > 0) until("end") else 0
        if (length > 0 && remaining == 0L) {
            // It may be read long after it ended, so count it on the day it ended.
            val ended = prefs.getLong("end_clock", 0)
            val day = Instant.ofEpochMilli(ended).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
            finish(studied = length, endedAt = ended, day = day)
        }
        val passRemaining = until("pass")
        return SessionState(
            name = prefs.getString("name", "").orEmpty(),
            // A session started by an older version has no list of its own.
            apps = prefs.getStringSet("session_apps", null)?.toSet() ?: allowedApps,
            notify = prefs.getStringSet("session_notify", null)?.toSet() ?: (prefs.getStringSet("session_apps", null)?.toSet() ?: allowedApps),
            endsAt = System.currentTimeMillis() + remaining,
            remaining = remaining,
            length = length,
            passApp = prefs.getString("pass_app", null).takeIf { passRemaining > 0 },
            passRemaining = passRemaining,
            endEarlyWait = if (prefs.contains("early_boot")) until("early") else null,
        ).withGrant()
    }

    private fun SessionState.withGrant(): SessionState {
        // It may be for a time range that has not begun.
        if (until("grant_start") > 0) return this
        val left = until("grant_end")
        if (left == 0L) return this
        return copy(
            grantApps = prefs.getStringSet("grant_apps", null).orEmpty().toSet(),
            grantAll = prefs.getBoolean("grant_all", false),
            grantRemaining = left,
        )
    }

    /** Opens what the key holder agreed to, for as long as they gave. */
    fun grant(ask: Ask, minutes: Int) = synchronized(LOCK) { allow(ask, minutes.coerceIn(1, 24 * 60 - 1)) }

    private fun allow(ask: Ask, minutes: Int) {
        if (!session().running) return
        val now = now()
        var delay = 0L
        var length = minutes * 60_000L
        if (ask.from != null) {
            val time = LocalDateTime.now()
            val to = (ask.from + minutes) % (24 * 60)
            val start = LocalDate.ofEpochDay(Schedule.oneOffDate(ask.from, to, time)).atStartOfDay()
                .plusMinutes(ask.from.toLong())
            val gap = Duration.between(time, start).toMillis()
            delay = gap.coerceAtLeast(0)
            // Accepted part way through the range: only what is left of it.
            if (gap < 0) length = (length + gap).coerceAtLeast(0)
        }
        prefs.edit()
            .putMoment("grant_start", now + delay)
            .putMoment("grant_end", now + delay + length)
            .putStringSet("grant_apps", ask.apps)
            .putBoolean("grant_all", ask.everything)
            .apply()
    }

    /** Why each pass was taken, for the key holder to read. */
    val passReasons: List<String>
        get() = prefs.getString("reasons", "").orEmpty().split('\n').filter { it.isNotEmpty() }

    /** How long before another code may be tried. */
    val codeWait get() = until("code_lock")

    /** Returns whether the code was right. Each code works once, and too many wrong ones mean a wait. */
    fun tryCode(secret: String, entered: String): Boolean = synchronized(LOCK) { verify(secret, entered) }

    private fun verify(secret: String, entered: String): Boolean {
        if (codeWait > 0) return false
        val step = Code.matchedStep(secret, entered, System.currentTimeMillis())
        // Turning the clock back must not bring a used code back to life.
        val holder = secret.hashCode()
        val used = if (prefs.getInt("code_holder", 0) == holder) prefs.getLong("code_step", -1) else -1
        if (step != null && step > used) {
            prefs.edit().remove("code_wrong").putLong("code_step", step).putInt("code_holder", holder).apply()
            return true
        }
        miss()
        return false
    }

    /** Counts a wrong code, including one the server turned down. */
    fun codeMissed() = synchronized(LOCK) { miss() }

    private fun miss() {
        // Old mistakes stop counting after as long as a lockout would have lasted.
        val before = if (until("code_decay") > 0) prefs.getInt("code_wrong", 0) else 0
        val wrong = before + 1
        val editor = prefs.edit()
        if (wrong >= Rules.CODE_TRIES) {
            editor.remove("code_wrong").putMoment("code_lock", now() + Rules.CODE_LOCKOUT)
        } else {
            editor.putInt("code_wrong", wrong).putMoment("code_decay", now() + Rules.CODE_LOCKOUT)
        }
        editor.apply()
    }

    /** The key holder's code ends the session outright. */
    fun unlockByCode() = synchronized(LOCK) {
        val session = session()
        if (session.running) stopNow(session)
    }

    fun usePass(app: String, reason: String = "") = synchronized(LOCK) { spend(app, reason) }

    private fun spend(app: String, reason: String) {
        if (Rules.passesLeft(day()) == 0 || !session().running) return
        prefs.edit()
            .putMoment("pass", now() + Rules.PASS_LENGTH)
            .putString("pass_app", app)
            .putInt("passes:${today()}", day().passes + 1)
            .putInt("session_passes", prefs.getInt("session_passes", 0) + 1)
            .putString("reasons", (passReasons + reason.replace('\n', ' ')).filter { it.isNotBlank() }.joinToString("\n"))
            .apply()
    }

    fun askToEndEarly(wait: Long = Rules.END_EARLY_WAIT) = prefs.edit().putMoment("early", now() + wait).apply()

    fun cancelEndEarly() = prefs.edit().remove("early_elapsed").remove("early_clock").remove("early_boot").apply()

    fun endEarly() = synchronized(LOCK) { stopIfAllowed() }

    private fun stopIfAllowed() {
        val session = session()
        if (session.running && session.endEarlyWait == 0L) stopNow(session)
    }

    private fun stopNow(session: SessionState) {
        prefs.getString("occurrence", null)?.let { skipped = it }
        finish(studied = session.length - session.remaining, endedAt = System.currentTimeMillis())
    }

    private fun finish(studied: Long, endedAt: Long, day: Long = today()) {
        // Already recorded, so the time is not counted twice.
        if (prefs.getLong("length", 0) <= 0) return
        prefs.edit()
            .putLong("studied:$day", day(day).studied + studied)
            .putString("last_name", prefs.getString("name", "").orEmpty())
            .putLong("last_studied", studied)
            .putLong("last_start", prefs.getLong("started", endedAt - studied))
            .putLong("last_end", endedAt)
            .putInt("last_passes", prefs.getInt("session_passes", 0))
            .apply()
        clearSession()
    }

    private fun clearSession() {
        Friends.forgetRequest(context)
        val editor = prefs.edit()
        for (key in listOf("length", "pass_app", "name", "session_apps", "session_notify", "started", "occurrence", "session_passes", "reasons", "grant_apps", "grant_all")) {
            editor.remove(key)
        }
        for (name in listOf("end", "pass", "early", "grant_start", "grant_end")) {
            editor.remove("${name}_elapsed").remove("${name}_clock").remove("${name}_boot")
        }
        editor.apply()
    }

    private fun now() = Moment(
        SystemClock.elapsedRealtime(),
        System.currentTimeMillis(),
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
    )

    private operator fun Moment.plus(millis: Long) = Moment(elapsed + millis, clock + millis, boot)

    private fun android.content.SharedPreferences.Editor.putMoment(name: String, moment: Moment) =
        putLong("${name}_elapsed", moment.elapsed)
            .putLong("${name}_clock", moment.clock)
            .putInt("${name}_boot", moment.boot)

    private fun until(name: String): Long {
        val now = now()
        val left = if (prefs.getInt("${name}_boot", -1) == now.boot) {
            prefs.getLong("${name}_elapsed", 0) - now.elapsed
        } else {
            prefs.getLong("${name}_clock", 0) - now.clock
        }
        return left.coerceAtLeast(0)
    }

    private companion object {
        // One for every Store, since they all write the same file.
        val LOCK = Any()
    }
}
