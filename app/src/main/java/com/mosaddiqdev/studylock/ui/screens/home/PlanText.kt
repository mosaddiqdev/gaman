package com.mosaddiqdev.studylock.ui.screens.home

import android.content.Context
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Timing
import com.mosaddiqdev.studylock.ui.components.clockTime
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** "7:00 PM to 9:00 PM, Mon, Wed" or "1 hour". */
fun Context.describe(timing: Timing): String = when (timing) {
    is Timing.Length -> if (timing.minutes % 60 == 0) {
        resources.getQuantityString(R.plurals.n_hours, timing.minutes / 60, timing.minutes / 60)
    } else {
        getString(R.string.minutes, timing.minutes)
    }
    is Timing.Range -> getString(
        R.string.range_summary,
        clockTime(this, timing.from),
        clockTime(this, timing.to),
        when {
            timing.date != null -> getString(R.string.once)
            timing.days.size == 7 -> getString(R.string.daily)
            else -> DayOfWeek.entries.filter { it.value in timing.days }
                .joinToString { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
        },
    )
}
