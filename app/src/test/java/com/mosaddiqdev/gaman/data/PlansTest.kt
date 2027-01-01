package com.mosaddiqdev.gaman.data

import com.mosaddiqdev.gaman.core.Plan
import com.mosaddiqdev.gaman.core.Timing
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlansTest {
    private val plan = Plan("p", "Maths", setOf("a"), Timing.Length(30))

    @Test fun aDamagedEntryIsLeftOutAndTheRestSurvive() {
        val text = "[${Plans.encode(plan)},{\"id\":\"broken\"},7]"
        assertEquals(listOf(plan), Plans.decodeAll(text))
    }

    @Test fun damagedTextMeansNoSessions() {
        assertEquals(emptyList<Plan>(), Plans.decodeAll("not json"))
    }
}
