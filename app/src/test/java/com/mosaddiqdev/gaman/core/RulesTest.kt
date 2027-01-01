package com.mosaddiqdev.gaman.core

import com.mosaddiqdev.gaman.core.Rules.DayRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    @org.junit.Test fun aFriendsYesOpensAppsButNeverSettings() {
        fun blocked(app: String, granted: Set<String> = emptySet(), all: Boolean = false) =
            Rules.isBlocked(app, emptySet(), emptySet(), setOf("settings"), null, granted, all)
        org.junit.Assert.assertTrue(blocked("video"))
        org.junit.Assert.assertFalse(blocked("video", granted = setOf("video")))
        org.junit.Assert.assertFalse(blocked("game", all = true))
        org.junit.Assert.assertTrue(blocked("settings", all = true))
    }

    @org.junit.Test fun writesCountdownsAndTotals() {
        org.junit.Assert.assertEquals("5:00", Rules.clock(300_000))
        org.junit.Assert.assertEquals("32:08", Rules.clock(1_927_001))
        org.junit.Assert.assertEquals("2:00:00", Rules.clock(7_200_000))
        org.junit.Assert.assertEquals("2:00", Rules.hoursAndMinutes(7_200_000))
        org.junit.Assert.assertEquals("0:45", Rules.hoursAndMinutes(2_700_000))
    }

    @org.junit.Test fun namesAreShortAndPlain() {
        org.junit.Assert.assertTrue(Rules.isValidName("mosaddiq_07"))
        for (bad in listOf("ab", "Rahim", "two words", "a".repeat(21))) {
            org.junit.Assert.assertFalse(bad, Rules.isValidName(bad))
        }
    }

    private fun blocked(app: String, pass: String? = null) = Rules.isBlocked(
        app = app,
        allowed = setOf("lecture", "settings"),
        alwaysOpen = setOf("phone"),
        alwaysLocked = setOf("settings"),
        passApp = pass,
    )

    @Test
    fun onlyChosenAndEssentialAppsOpen() {
        assertFalse(blocked("lecture"))
        assertFalse(blocked("phone"))
        assertTrue(blocked("game"))
    }

    @Test
    fun settingsStaysLockedEvenIfChosen() {
        assertTrue(blocked("settings"))
    }

    @Test
    fun emergencyPassOpensOneApp() {
        assertFalse(blocked("chat", pass = "chat"))
        assertTrue(blocked("game", pass = "chat"))
    }

    @Test
    fun passesNeverGoBelowZero() {
        assertEquals(2, Rules.passesLeft(DayRecord()))
        assertEquals(0, Rules.passesLeft(DayRecord(passes = 3)))
    }

    @Test
    fun endingEarlyTakesFiveMinutes() {
        assertNull(Rules.endEarlyWait(null, 1_000))
        assertEquals(240_000L, Rules.endEarlyWait(0, 60_000))
        assertEquals(0L, Rules.endEarlyWait(0, 900_000))
    }

    @Test
    fun runCountsBackFromTodayOrYesterday() {
        val days = mapOf(10L to DayRecord(100), 9L to DayRecord(100), 8L to DayRecord(100, passes = 1))
        val record = { day: Long -> days[day] ?: DayRecord() }
        assertEquals(2, Rules.daysWithoutPass(10, record))
        assertEquals(2, Rules.daysWithoutPass(11, record))
        assertEquals(0, Rules.daysWithoutPass(12, record))
    }

    @Test
    fun examCountdownHidesAfterTheDate() {
        assertEquals(0L, Rules.daysUntil(20, 20))
        assertNull(Rules.daysUntil(19, 20))
        assertNull(Rules.daysUntil(null, 20))
    }

    @Test
    fun aPassCannotOpenAnAlwaysLockedApp() {
        assertTrue(blocked("settings", pass = "settings"))
    }

    @Test
    fun countdownsNeverGoBelowZero() {
        assertEquals("0:00", Rules.clock(-5_000))
    }
}
