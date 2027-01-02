package com.mosaddiqdev.gaman.data

import android.content.Context
import com.mosaddiqdev.gaman.core.Code
import com.mosaddiqdev.gaman.core.Rules
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StoreTest {
    private val secret = "3132333435363738393031323334353637383930"
    private lateinit var store: Store

    @Before fun fresh() {
        store = Store(RuntimeEnvironment.getApplication())
    }

    private fun step() = System.currentTimeMillis() / Code.STEP

    private fun wrongCode(): String {
        val right = (-1L..1L).map { Code.at(secret, step() + it) }
        return (0..9).map { "$it".repeat(6) }.first { it !in right }
    }

    @Test fun aCodeWorksOnce() {
        val code = Code.at(secret, step())
        assertTrue(store.tryCode(secret, code))
        assertFalse(store.tryCode(secret, code))
    }

    @Test fun anEarlierCodeIsRefusedAfterALaterOne() {
        val earlier = Code.at(secret, step() - 1)
        assertTrue(store.tryCode(secret, Code.at(secret, step())))
        assertFalse(store.tryCode(secret, earlier))
    }

    @Test fun fiveWrongCodesInARowMeanAWait() {
        repeat(Rules.CODE_TRIES) { store.tryCode(secret, wrongCode()) }
        assertTrue(store.codeWait > 0)
    }

    @Test fun codesTheServerTurnsDownCountToo() {
        repeat(Rules.CODE_TRIES) { store.codeMissed() }
        assertTrue(store.codeWait > 0)
    }

    @Test fun anUnansweredRequestDoesNotOutliveItsSession() {
        val friends = RuntimeEnvironment.getApplication().getSharedPreferences("friends", Context.MODE_PRIVATE)
        friends.edit().putString("pending", "{}").putBoolean("declined", true).apply()
        store.startSession("Maths", emptySet(), 60_000)
        assertFalse(friends.contains("pending"))
        assertFalse(friends.contains("declined"))
    }

    @Test fun oldWrongCodesStopCounting() {
        repeat(Rules.CODE_TRIES - 1) { store.tryCode(secret, wrongCode()) }
        ShadowSystemClock.advanceBy(Duration.ofMillis(Rules.CODE_LOCKOUT + 1_000))
        store.tryCode(secret, wrongCode())
        assertEquals(0L, store.codeWait)
    }
}
