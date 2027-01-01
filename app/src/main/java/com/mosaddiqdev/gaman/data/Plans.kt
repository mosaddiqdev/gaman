package com.mosaddiqdev.gaman.data

import com.mosaddiqdev.gaman.core.Plan
import com.mosaddiqdev.gaman.core.Timing
import org.json.JSONArray
import org.json.JSONObject

/** Saved sessions as text, for storage and for surviving a screen rotation. */
object Plans {
    fun encode(plan: Plan): String = json(plan).toString()

    fun decode(text: String): Plan = plan(JSONObject(text))

    fun encodeAll(plans: List<Plan>): String = JSONArray(plans.map(::json)).toString()

    /** A damaged entry is left out, so it cannot take the other sessions or the app with it. */
    fun decodeAll(text: String): List<Plan> {
        val array = runCatching { JSONArray(text) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { runCatching { plan(array.getJSONObject(it)) }.getOrNull() }
    }

    private fun json(plan: Plan) = JSONObject()
        .put("id", plan.id)
        .put("name", plan.name)
        .put("apps", JSONArray(plan.apps.toList()))
        .apply { plan.notify?.let { put("notify", JSONArray(it.toList())) } }
        .apply {
            when (val timing = plan.timing) {
                is Timing.Length -> put("minutes", timing.minutes)
                is Timing.Range -> {
                    put("from", timing.from).put("to", timing.to).put("days", JSONArray(timing.days.toList()))
                    timing.date?.let { put("date", it) }
                }
            }
        }

    private fun plan(json: JSONObject): Plan {
        val apps = json.getJSONArray("apps")
        val timing = if (json.has("minutes")) {
            Timing.Length(json.getInt("minutes"))
        } else {
            val days = json.getJSONArray("days")
            Timing.Range(
                from = json.getInt("from"),
                to = json.getInt("to"),
                days = List(days.length()) { days.getInt(it) }.toSet(),
                date = if (json.has("date")) json.getLong("date") else null,
            )
        }
        return Plan(
            id = json.getString("id"),
            name = json.getString("name"),
            apps = List(apps.length()) { apps.getString(it) }.toSet(),
            timing = timing,
            notify = if (json.has("notify")) json.getJSONArray("notify").let { n -> List(n.length()) { n.getString(it) }.toSet() } else null,
        )
    }
}
