package com.mosaddiqdev.studylock.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.mosaddiqdev.studylock.core.Rules
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A moment that changing the phone's clock cannot move, unless the phone also restarts. */
private data class Moment(val elapsed: Long, val clock: Long, val boot: Int)

data class Profile(val exam: String = "", val examDay: Long? = null, val reason: String = "")

data class SessionState(
    val remaining: Long,
    val length: Long,
    val passApp: String?,
    val passRemaining: Long,
    val endEarlyWait: Long?,
) {
    val running get() = remaining > 0
}

/** Everything is saved on the phone, so the lock never depends on a network. */
class Store(private val context: Context) {
    private val prefs = context.getSharedPreferences("study", Context.MODE_PRIVATE)
    // The app list keeps the file it has used since the first version.
    private val rules = context.getSharedPreferences("rules", Context.MODE_PRIVATE)

    var allowedApps: Set<String>
        get() = rules.getStringSet("allowed_apps", emptySet()).orEmpty().toSet()
        set(value) = rules.edit().putStringSet("allowed_apps", value).apply()

    var emergencyApps: Set<String>
        get() = rules.getStringSet("emergency_apps", emptySet()).orEmpty().toSet()
        set(value) = rules.edit().putStringSet("emergency_apps", value).apply()

    var onboarded: Boolean
        get() = prefs.getBoolean("onboarded", false)
        set(value) = prefs.edit().putBoolean("onboarded", value).apply()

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

    fun startSession(minutes: Int) {
        val length = minutes * 60_000L
        clearSession()
        prefs.edit().putMoment("end", now() + length).putLong("length", length).apply()
    }

    /** Reads the running session, and records it in today's total once it is over. */
    fun session(): SessionState {
        val length = prefs.getLong("length", 0)
        val remaining = if (length > 0) until("end") else 0
        if (length > 0 && remaining == 0L) {
            // It may be read long after it ended, so count it on the day it ended.
            val ended = Instant.ofEpochMilli(prefs.getLong("end_clock", 0)).atZone(ZoneId.systemDefault())
            finish(studied = length, day = ended.toLocalDate().toEpochDay())
        }
        val passRemaining = until("pass")
        return SessionState(
            remaining = remaining,
            length = length,
            passApp = prefs.getString("pass_app", null).takeIf { passRemaining > 0 },
            passRemaining = passRemaining,
            endEarlyWait = if (prefs.contains("early_boot")) until("early") else null,
        )
    }

    fun usePass(app: String) {
        if (Rules.passesLeft(day()) == 0 || !session().running) return
        prefs.edit()
            .putMoment("pass", now() + Rules.PASS_LENGTH)
            .putString("pass_app", app)
            .putInt("passes:${today()}", day().passes + 1)
            .apply()
    }

    fun askToEndEarly() = prefs.edit().putMoment("early", now() + Rules.END_EARLY_WAIT).apply()

    fun cancelEndEarly() = prefs.edit().remove("early_elapsed").remove("early_clock").remove("early_boot").apply()

    fun endEarly() {
        val session = session()
        if (session.running && session.endEarlyWait == 0L) finish(studied = session.length - session.remaining)
    }

    private fun finish(studied: Long, day: Long = today()) {
        val total = day(day).studied + studied
        clearSession()
        prefs.edit().putLong("studied:$day", total).apply()
    }

    private fun clearSession() {
        val editor = prefs.edit().remove("length").remove("pass_app")
        for (name in listOf("end", "pass", "early")) {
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
}
