package com.mosaddiqdev.gaman.core

import java.time.LocalDate
import java.time.LocalDateTime

private const val DAY = 24 * 60
private const val WEEK = 7 * DAY

/** When a saved session runs. */
sealed interface Timing {
    /** Started by hand and lasts this long. */
    data class Length(val minutes: Int) : Timing

    /**
     * Starts by itself. [from] and [to] are minutes after midnight, and [to] may
     * be on the next day. A one-off has a [date]; otherwise it repeats on [days],
     * where Monday is 1.
     */
    data class Range(val from: Int, val to: Int, val days: Set<Int> = emptySet(), val date: Long? = null) : Timing {
        /** In minutes. The same start and end means round the clock, never nothing. */
        val length get() = (to - from + DAY - 1) % DAY + 1

        fun runsOn(day: LocalDate) = if (date != null) day.toEpochDay() == date else day.dayOfWeek.value in days

        fun startOn(day: LocalDate): LocalDateTime = day.atStartOfDay().plusMinutes(from.toLong())
    }
}

/** [notify] is the apps whose notifications come through while it runs; null means every allowed app. */
data class Plan(val id: String, val name: String, val apps: Set<String>, val timing: Timing, val notify: Set<String>? = null) {
    val notifyApps get() = notify ?: apps

    /** Changes the allowed apps; a newly allowed app brings its notifications, and a removed one takes them away. */
    fun withApps(new: Set<String>) = copy(apps = new, notify = notifyApps.intersect(new) + (new - apps))
}

data class Occurrence(val plan: Plan, val start: LocalDateTime, val end: LocalDateTime) {
    /** Names this run among all runs of the plan. */
    val key get() = "${plan.id}@$start"
}

/** What to do about a scheduled session whose time it is. */
enum class Due { Lock, NoHolder, NotReady, Leave }

object Schedule {
    /**
     * [occurrence] names this run, [skipped] is one already ended early and [missed] one that
     * found no key holder. Nobody is ever locked with no one to let them out, and a run that
     * was missed stays missed, so choosing a holder later does not lock the phone by surprise.
     * Without the permissions to lock ([canLock]) it waits for them instead.
     */
    fun due(occurrence: String, skipped: String?, missed: String?, hasHolder: Boolean, left: Long, canLock: Boolean = true): Due = when {
        occurrence == skipped || occurrence == missed || left <= 1_000 -> Due.Leave
        !hasHolder -> Due.NoHolder
        !canLock -> Due.NotReady
        else -> Due.Lock
    }

    private fun occurrences(plans: List<Plan>, now: LocalDateTime) = plans.flatMap { plan ->
        val range = plan.timing as? Timing.Range ?: return@flatMap emptyList()
        // Yesterday catches a session that runs past midnight.
        (-1L..7L).map { now.toLocalDate().plusDays(it) }.filter(range::runsOn).map { day ->
            val start = range.startOn(day)
            Occurrence(plan, start, start.plusMinutes(range.length.toLong()))
        }
    }

    /** The scheduled session that should be locking the phone right now. */
    fun active(plans: List<Plan>, now: LocalDateTime): Occurrence? =
        occurrences(plans, now).firstOrNull { !now.isBefore(it.start) && now.isBefore(it.end) }

    fun next(plans: List<Plan>, now: LocalDateTime): Occurrence? =
        occurrences(plans, now).filter { it.start.isAfter(now) }.minByOrNull { it.start }

    /** A one-off whose time has gone by. */
    fun isOver(plan: Plan, now: LocalDateTime): Boolean {
        val range = plan.timing as? Timing.Range ?: return false
        val date = range.date ?: return false
        return !now.isBefore(range.startOn(LocalDate.ofEpochDay(date)).plusMinutes(range.length.toLong()))
    }

    /** The date a one-off saved now should run: today if it has not ended yet, else tomorrow. */
    fun oneOffDate(from: Int, to: Int, now: LocalDateTime): Long {
        val range = Timing.Range(from, to)
        val today = now.toLocalDate()
        // One that began late yesterday may still have time left.
        return listOf(today.minusDays(1), today, today.plusDays(1))
            .first { range.startOn(it).plusMinutes(range.length.toLong()).isAfter(now) }
            .toEpochDay()
    }

    /** Whether two scheduled sessions would ever cover the same minute. */
    fun overlaps(a: Timing.Range, b: Timing.Range): Boolean {
        fun starts(range: Timing.Range): List<Int> {
            val days = range.date?.let { setOf(LocalDate.ofEpochDay(it).dayOfWeek.value) } ?: range.days
            return days.map { (it - 1) * DAY + range.from }
        }
        // The week is a circle, so Sunday night can run into Monday morning.
        return starts(a).any { first ->
            starts(b).any { second ->
                (second - first + WEEK) % WEEK < a.length || (first - second + WEEK) % WEEK < b.length
            }
        }
    }
}
