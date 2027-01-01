package com.mosaddiqdev.gaman.lock

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import com.mosaddiqdev.gaman.core.Plan
import com.mosaddiqdev.gaman.core.Timing
import com.mosaddiqdev.gaman.data.Friends
import com.mosaddiqdev.gaman.data.Holder
import com.mosaddiqdev.gaman.data.Store
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SchedulerTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private lateinit var store: Store

    /** A daily session that began five minutes ago. */
    @Before fun aSessionIsDue() {
        store = Store(context)
        val now = LocalDateTime.now()
        val from = (now.hour * 60 + now.minute - 5 + 24 * 60) % (24 * 60)
        val range = Timing.Range(from, (from + 60) % (24 * 60), (1..7).toSet())
        store.plans = listOf(Plan("p", "Physics revision", emptySet(), range))
    }

    private fun titles() = shadowOf(context.getSystemService(NotificationManager::class.java))
        .allNotifications.map { it.extras.getCharSequence(Notification.EXTRA_TITLE).toString() }

    @Test fun withNoHolderItDoesNotLockAndSaysSo() {
        Scheduler.sync(context)
        assertFalse(store.session().running)
        assertEquals(listOf("Physics revision didn’t start"), titles())
    }

    @Test fun aHolderChosenAfterwardsDoesNotLockTheMissedRun() {
        Scheduler.sync(context)
        Friends(context).heard(Holder("rahim", "00", null))
        Scheduler.sync(context)
        assertFalse(store.session().running)
    }

    @Test fun withAHolderItLocks() {
        Friends(context).heard(Holder("rahim", "00", null))
        Scheduler.sync(context)
        assertTrue(store.session().running)
        assertEquals(emptyList<String>(), titles())
    }
}
