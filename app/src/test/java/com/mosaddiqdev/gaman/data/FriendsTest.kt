package com.mosaddiqdev.gaman.data

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FriendsTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private lateinit var friends: Friends
    private val rahim = Holder("rahim", "00", null)

    @Before fun fresh() {
        friends = Friends(context)
    }

    private fun linkSent() {
        context.getSharedPreferences("friends", Context.MODE_PRIVATE).edit()
            .putString("invite", "link").putLong("invite_at", System.currentTimeMillis()).commit()
    }

    @Test fun aFriendAcceptingTheLinkIsNews() {
        linkSent()
        assertEquals("link", friends.savedInvite)
        friends.heard(rahim)
        assertTrue(friends.news)
        assertNull(friends.savedInvite)
    }

    @Test fun aHolderSeenWithNoLinkOutIsNotNews() {
        friends.heard(rahim)
        assertFalse(friends.news)
    }

    @Test fun aHolderWhoStopsIsRememberedUntilTheNextOne() {
        friends.heard(rahim)
        friends.heard(null)
        assertEquals("rahim", friends.lost)
        friends.heard(Holder("karim", "00", null))
        assertNull(friends.lost)
    }

    @Test fun aRemovalTheStudentAskedForIsNotNews() {
        friends.heard(rahim.copy(removalAt = 1_800_000_000))
        friends.heard(null)
        assertNull(friends.lost)
    }
}
