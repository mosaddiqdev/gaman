package com.mosaddiqdev.gaman.core

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {
    // 17 December 2026 is a Thursday, day 4.
    private val thursday = LocalDate.of(2026, 12, 17)

    private fun at(hour: Int, minute: Int = 0, day: LocalDate = thursday) = day.atTime(hour, minute)
    private fun range(from: Int, to: Int, vararg days: Int) = Timing.Range(from * 60, to * 60, days.toSet())
    private fun plan(timing: Timing, id: String = "a") = Plan(id, "Physics", emptySet(), timing)

    private fun active(timing: Timing, now: LocalDateTime) = Schedule.active(listOf(plan(timing)), now)

    @Test fun locksFromStartUpToButNotIncludingEnd() {
        val evening = range(19, 21, 4)
        assertNull(active(evening, at(18, 59)))
        assertEquals(at(21), active(evening, at(19))?.end)
        assertNull(active(evening, at(21)))
    }

    @Test fun staysQuietOnOtherDays() {
        assertNull(active(range(19, 21, 1, 2), at(20)))
    }

    @Test fun runsPastMidnight() {
        val night = range(23, 1, 4)
        assertEquals(at(1, day = thursday.plusDays(1)), active(night, at(0, 30, thursday.plusDays(1)))?.end)
    }

    @Test fun findsTheNextStartNextWeek() {
        val next = Schedule.next(listOf(plan(range(7, 8, 4))), at(9))
        assertEquals(at(7, day = thursday.plusDays(7)), next?.start)
    }

    @Test fun lengthSessionsNeverStartByThemselves() {
        assertNull(active(Timing.Length(45), at(12)))
        assertNull(Schedule.next(listOf(plan(Timing.Length(45))), at(12)))
    }

    @Test fun oneOffRunsOnItsDateThenIsOver() {
        val date = Schedule.oneOffDate(19 * 60, 21 * 60, at(12))
        val once = Timing.Range(19 * 60, 21 * 60, date = date)
        assertEquals(thursday.toEpochDay(), date)
        assertFalse(Schedule.isOver(plan(once), at(20)))
        assertTrue(Schedule.isOver(plan(once), at(21)))
        assertNull(active(once, at(20, day = thursday.plusDays(7))))
    }

    @Test fun oneOffForAPassedTimeMeansTomorrow() {
        assertEquals(thursday.toEpochDay() + 1, Schedule.oneOffDate(7 * 60, 8 * 60, at(12)))
    }

    @Test fun findsOverlaps() {
        assertTrue(Schedule.overlaps(range(19, 21, 1), range(20, 22, 1)))
        assertTrue(Schedule.overlaps(range(20, 22, 1), range(19, 21, 1)))
        assertFalse(Schedule.overlaps(range(19, 21, 1), range(21, 22, 1)))
        assertFalse(Schedule.overlaps(range(19, 21, 1), range(19, 21, 2)))
    }

    @Test fun findsOverlapFromSundayNightIntoMonday() {
        assertTrue(Schedule.overlaps(range(23, 2, 7), range(1, 3, 1)))
    }

    @Test fun theSameStartAndEndMeansRoundTheClock() {
        assertEquals(24 * 60, Timing.Range(600, 600).length)
        assertEquals(60, Timing.Range(23 * 60 + 30, 30).length)
    }

    @Test fun aScheduledSessionNeedsAKeyHolder() {
        assertEquals(Due.Lock, Schedule.due("a@19", null, null, hasHolder = true, left = 60_000))
        assertEquals(Due.NoHolder, Schedule.due("a@19", null, null, hasHolder = false, left = 60_000))
        assertEquals(Due.NotReady, Schedule.due("a@19", null, null, hasHolder = true, left = 60_000, canLock = false))
    }

    @Test fun aMissedOrEndedRunStaysThatWay() {
        assertEquals(Due.Leave, Schedule.due("a@19", null, "a@19", hasHolder = true, left = 60_000))
        assertEquals(Due.Leave, Schedule.due("a@19", "a@19", null, hasHolder = true, left = 60_000))
        assertEquals(Due.Lock, Schedule.due("a@20", "a@19", "a@19", hasHolder = true, left = 60_000))
    }
}
