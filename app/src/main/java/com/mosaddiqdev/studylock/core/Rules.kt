package com.mosaddiqdev.studylock.core

/** Study rules in plain Kotlin, so they can be tested without a phone. Times are in milliseconds. */
object Rules {
    const val PASSES_PER_DAY = 2
    const val PASS_LENGTH = 5 * 60_000L
    const val END_EARLY_WAIT = 5 * 60_000L

    data class DayRecord(val studied: Long = 0, val passes: Int = 0)

    fun passesLeft(today: DayRecord) = (PASSES_PER_DAY - today.passes).coerceAtLeast(0)

    /** How much longer before a session can be ended early, or null if nobody asked to. */
    fun endEarlyWait(askedAt: Long?, now: Long): Long? =
        askedAt?.let { (it + END_EARLY_WAIT - now).coerceAtLeast(0) }

    fun isBlocked(
        app: String,
        allowed: Set<String>,
        alwaysOpen: Set<String>,
        alwaysLocked: Set<String>,
        passApp: String?,
    ): Boolean = when (app) {
        passApp -> false
        in alwaysLocked -> true
        in alwaysOpen -> false
        else -> app !in allowed
    }

    /**
     * Study days in a row without an emergency pass. A day with no study ends the
     * run, except today, which may simply not have started yet.
     */
    fun daysWithoutPass(today: Long, record: (day: Long) -> DayRecord): Int {
        var day = today
        if (record(day) == DayRecord()) day--
        var run = 0
        while (record(day).studied > 0 && record(day).passes == 0) {
            run++
            day--
        }
        return run
    }

    /** Small letters, numbers and underscores, so a name is easy to say and share. */
    fun isValidName(name: String) = Regex("[a-z0-9_]{3,20}").matches(name)

    /** Whole days until the exam, or null once it has passed or if none is set. */
    fun daysUntil(examDay: Long?, today: Long): Long? = examDay?.let { it - today }?.takeIf { it >= 0 }
}
