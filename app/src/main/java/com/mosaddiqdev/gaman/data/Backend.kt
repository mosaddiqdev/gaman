package com.mosaddiqdev.gaman.data

import android.content.Context
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import org.json.JSONTokener

/** The server said no. [reason] is its short name for why. */
class Refused(val reason: String, val status: Int = 0) : Exception(reason)

/**
 * The few server calls the app makes. There is no sign up: the phone gets an
 * anonymous account the first time it needs one. These block, so call them off
 * the main thread.
 */
class Backend(context: Context) {
    private val prefs = context.getSharedPreferences("account", Context.MODE_PRIVATE)

    /** Runs a database function and returns what it gave back. */
    fun call(name: String, args: JSONObject = JSONObject()): Any? {
        val token = token()
        return try {
            post("/rest/v1/rpc/$name", args, token)
        } catch (e: Refused) {
            // The server can reject a token the phone still thinks is good, after a clock change say.
            if (e.status != 401) throw e
            post("/rest/v1/rpc/$name", args, token(rejected = token))
        }
    }

    // One refresh at a time, because each refresh token works only once.
    private fun token(rejected: String? = null): String = synchronized(lock) {
        val access = prefs.getString("access", null)
        val refresh = prefs.getString("refresh", null)
        val fits = access != rejected && System.currentTimeMillis() < prefs.getLong("expires", 0) - 60_000
        if (access != null && fits) return access
        val session = if (refresh == null) {
            post("/auth/v1/signup", JSONObject().put("data", JSONObject()), null)
        } else {
            post("/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh), null)
        } as JSONObject
        val fresh = session.getString("access_token")
        prefs.edit()
            .putString("access", fresh)
            .putString("refresh", session.getString("refresh_token"))
            .putLong("expires", System.currentTimeMillis() + session.getLong("expires_in") * 1000)
            .commit()
        fresh
    }

    private fun post(path: String, body: JSONObject, token: String?): Any? {
        val connection = URL(URL_BASE + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.doOutput = true
            connection.setRequestProperty("apikey", PUBLIC_KEY)
            connection.setRequestProperty("Content-Type", "application/json")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }

            val ok = connection.responseCode in 200..299
            val text = (if (ok) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            val value = if (text.isBlank()) null else JSONTokener(text).nextValue()
            if (!ok) {
                if (connection.responseCode >= 500) throw IOException("Server error ${connection.responseCode}")
                val error = value as? JSONObject
                throw Refused(
                    error?.optString("message").orEmpty().ifEmpty { "${connection.responseCode}" },
                    connection.responseCode,
                )
            }
            return value.takeUnless { it == JSONObject.NULL }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val URL_BASE = "https://rihaynfoonfxbmdbovfk.supabase.co"
        // Made to be public. The database decides what each account may do.
        private const val PUBLIC_KEY = "sb_publishable_1n2DlGAMT2HFerwnRVEo8g_3sk25RZT"
        private val lock = Any()
    }
}
