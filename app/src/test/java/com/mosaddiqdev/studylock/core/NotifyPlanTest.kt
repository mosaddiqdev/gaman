package com.mosaddiqdev.studylock.core

import org.junit.Assert.assertEquals
import org.junit.Test

class NotifyPlanTest {
    private val plan = Plan("p", "Maths", setOf("a", "b"), Timing.Length(30))

    @Test fun everyAllowedAppNotifiesUntilChosen() = assertEquals(setOf("a", "b"), plan.notifyApps)

    @Test fun mutedAppStaysMutedWhenAnotherIsAdded() {
        val muted = plan.copy(notify = setOf("a"))
        assertEquals(setOf("a", "c"), muted.withApps(setOf("a", "b", "c")).notifyApps)
    }

    @Test fun removedAppLosesItsNotifications() {
        assertEquals(setOf("a"), plan.withApps(setOf("a")).notifyApps)
    }
}
