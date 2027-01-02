package com.mosaddiqdev.gaman.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** [removalAt] is when a removal without the code takes effect. */
data class Holder(val name: String, val secret: String, val removalAt: Long?)

/** An unlock request that has not been answered yet. */
data class Ask(
    val id: String,
    val apps: Set<String>,
    val everything: Boolean,
    val minutes: Int,
    /** Minutes after midnight, when it was asked for a time range. */
    val from: Int?,
)

/**
 * The link to the key holder. It is kept on the phone, so the code works
 * offline and switching the internet off does not lift the lock. Everything
 * that talks to the server blocks.
 */
class Friends(private val context: Context) {
    private val prefs = context.getSharedPreferences("friends", Context.MODE_PRIVATE)
    private val backend = Backend(context)

    var holder: Holder?
        get() = prefs.getString("holder", null)?.let {
            runCatching {
                val json = JSONObject(it)
                Holder(json.getString("name"), json.getString("secret"), json.optLong("removal_at").takeIf { at -> at > 0 })
            }.getOrNull()
        }
        private set(value) {
            val json = value?.let {
                JSONObject().put("name", it.name).put("secret", it.secret).put("removal_at", it.removalAt ?: 0)
            }
            prefs.edit().putString("holder", json?.toString()).apply()
        }

    /** The name of a holder who stopped on their own, until there is a new one. */
    var lost: String?
        get() = prefs.getString("lost", null)
        private set(value) = prefs.edit().putString("lost", value).apply()

    /** Set when a friend has just accepted, until the app has said so. */
    var news: Boolean
        get() = prefs.getBoolean("news", false)
        set(value) = prefs.edit().putBoolean("news", value).apply()

    /** The name claimed on the server, if any. */
    var claimed: String?
        get() = prefs.getString("claimed", null)
        private set(value) = prefs.edit().putString("claimed", value).apply()

    /** The code that proves a name is yours after a reinstall. Only its hash is on the server. */
    var recovery: String?
        get() = prefs.getString("recovery", null)
        private set(value) = prefs.edit().putString("recovery", value).apply()

    /** Shown in groups of four so it is easy to copy by eye. */
    val recoveryText: String? get() = recovery?.chunked(4)?.joinToString("-")

    var recoveryShown: Boolean
        get() = prefs.getBoolean("recovery_shown", false)
        set(value) = prefs.edit().putBoolean("recovery_shown", value).apply()

    private fun newRecovery(): String {
        // No 0, 1, I or O, so nothing can be misread.
        val letters = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = java.security.SecureRandom()
        return buildString { repeat(16) { append(letters[random.nextInt(letters.length)]) } }
    }

    fun claim(name: String) {
        // Kept before the call: if the answer gets lost, the retry sends the same code.
        val code = recovery ?: prefs.getString("recovery_draft", null)
            ?: newRecovery().also { prefs.edit().putString("recovery_draft", it).commit() }
        backend.call("claim_username", JSONObject().put("name", name).put("recovery", code))
        recovery = code
        claimed = name
        prefs.edit().remove("recovery_draft").apply()
    }

    /** Makes a code for a name claimed before codes existed. */
    fun ensureRecovery() {
        val name = claimed ?: return
        if (recovery == null) claim(name)
    }

    /** Takes a name back after a reinstall, with the code saved when it was first claimed. */
    fun recover(name: String, code: String) {
        val clean = code.uppercase().filter { it.isLetterOrDigit() }
        backend.call("recover_username", JSONObject().put("name", name).put("recovery", clean))
        recovery = clean
        recoveryShown = true
        claimed = name
    }

    /** Asks the server who holds the key. The saved answer stays if this fails. */
    fun refresh() {
        if (claimed == null) return
        val json = (backend.call("friends") as JSONObject).optJSONObject("holder")
        heard(
            json?.let {
                Holder(it.getString("name"), it.getString("secret"), it.optLong("removal_at").takeIf { at -> at > 0 })
            },
        )
    }

    /** Takes in the server's answer, and notes a friend arriving or leaving. */
    internal fun heard(now: Holder?): Unit = synchronized(lock) {
        val before = holder
        holder = now
        if (now == null) {
            // A removal the student asked for is no news to them.
            if (before != null && before.removalAt == null) lost = before.name
        } else {
            lost = null
            if (before == null && prefs.contains("invite")) news = true
            prefs.edit().remove("invite").apply()
        }
    }

    /** The link still out, if there is a recent one. */
    val savedInvite: String?
        get() = prefs.getString("invite", null)
            ?.takeIf { System.currentTimeMillis() - prefs.getLong("invite_at", 0) in 0 until INVITE_KEPT }

    /**
     * The link to send a friend. The same one is given again for a while, so opening the screen
     * twice does not leave the first friend with a different link from the second.
     */
    fun inviteLink(): String = savedInvite ?: "$SITE#invite=${backend.call("create_invite") as String}".also {
        prefs.edit().putString("invite", it).putLong("invite_at", System.currentTimeMillis()).apply()
    }

    fun send(apps: Set<String>, names: List<String>, everything: Boolean, minutes: Int, from: Int?, reason: String) {
        val args = JSONObject()
            .put("apps", JSONArray(names))
            .put("everything", everything)
            .put("minutes", minutes)
            .put("from_minute", from ?: JSONObject.NULL)
            .put("reason", reason)
        val id = backend.call("send_request", args) as String
        pending = Ask(id, apps, everything, minutes, from)
        declined = false
    }

    var pending: Ask?
        get() = prefs.getString("pending", null)?.let {
            runCatching {
                val json = JSONObject(it)
                val apps = json.getJSONArray("apps")
                Ask(
                    id = json.getString("id"),
                    apps = List(apps.length()) { index -> apps.getString(index) }.toSet(),
                    everything = json.getBoolean("everything"),
                    minutes = json.getInt("minutes"),
                    from = if (json.has("from")) json.getInt("from") else null,
                )
            }.getOrNull()
        }
        set(value) {
            val json = value?.let {
                JSONObject().put("id", it.id).put("apps", JSONArray(it.apps.toList()))
                    .put("everything", it.everything).put("minutes", it.minutes).putOpt("from", it.from)
            }
            prefs.edit().putString("pending", json?.toString()).apply()
        }

    /** Whether the last request was turned down. */
    var declined: Boolean
        get() = prefs.getBoolean("declined", false)
        set(value) = prefs.edit().putBoolean("declined", value).apply()

    /** Looks for an answer, and opens what was allowed. */
    fun poll(store: Store) {
        val ask = pending ?: return
        val json = backend.call("request_state", JSONObject().put("request", ask.id)) as? JSONObject
        // The answer may arrive twice, from the screen and from the lock service.
        synchronized(lock) {
            if (pending?.id != ask.id) return
            when (json?.optString("state")) {
                "pending" -> return
                "accepted" -> store.grant(ask, json.getInt("granted_minutes"))
                "declined" -> declined = true
            }
            pending = null
        }
    }

    fun putStatus(status: JSONObject) {
        backend.call("put_status", JSONObject().put("status", status))
    }

    fun requestRemoval() {
        backend.call("request_removal")
        refresh()
    }

    fun cancelRemoval() {
        backend.call("cancel_removal")
        refresh()
    }

    fun remove(code: String) {
        backend.call("remove_holder", JSONObject().put("code", code))
        // Forgotten first, so their going is not reported back as news.
        holder = null
        lost = null
        refresh()
    }

    companion object {
        const val SITE = "https://mosaddiqdev.github.io/gaman/"
        private const val INVITE_KEPT = 12 * 60 * 60_000L
        private val lock = Any()

        /** A request belongs to the session it was made in. */
        internal fun forgetRequest(context: Context) {
            context.getSharedPreferences("friends", Context.MODE_PRIVATE).edit().remove("pending").remove("declined").apply()
        }
    }
}
