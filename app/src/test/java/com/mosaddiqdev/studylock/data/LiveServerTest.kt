package com.mosaddiqdev.studylock.data

import android.content.Context
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Walks the app's own server code through a whole friendship against the real
 * database. It makes accounts named "citest_…", so it only runs when asked.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LiveServerTest {
    @Test fun askAndAnswer() {
        assumeTrue(System.getenv("LIVE_SERVER") == "true")
        val app = RuntimeEnvironment.getApplication()
        val run = System.currentTimeMillis().toString(36)
        val owner = Friends(app)
        // A second phone: the same code, saving somewhere else.
        val other = object : android.content.ContextWrapper(app) {
            override fun getSharedPreferences(name: String, mode: Int) = super.getSharedPreferences("other-$name", mode)
        } as Context
        val holder = Backend(other)

        owner.claim("citest_o$run")
        holder.call("claim_username", JSONObject().put("name", "citest_h$run"))
        val invite = owner.inviteLink().substringAfter("#invite=")
        assertEquals("citest_o$run", holder.call("peek_invite", JSONObject().put("invite", invite)))
        holder.call("accept_invite", JSONObject().put("invite", invite))
        owner.refresh()
        assertEquals("citest_h$run", owner.holder?.name)

        owner.putStatus(JSONObject().put("locked", true))
        owner.send(setOf("a.b"), listOf("Video"), false, 30, null, "lecture")
        val asked = owner.pending!!
        holder.call("answer_request", JSONObject().put("request", asked.id).put("accept", false).put("give_minutes", 5))
        owner.poll(Store(app))
        assertEquals(true, owner.declined)
        assertEquals(null, owner.pending)

        owner.requestRemoval()
        assertEquals(true, owner.holder?.removalAt != null)
        owner.cancelRemoval()
        val code = com.mosaddiqdev.studylock.core.Code.at(owner.holder!!.secret, System.currentTimeMillis() / com.mosaddiqdev.studylock.core.Code.STEP)
        owner.remove(code)
        assertEquals(null, owner.holder)
    }
}
