package com.mosaddiqdev.studylock.ui.components

import android.content.Context
import android.text.format.DateFormat
import java.util.Calendar

/** "7:00 PM", following the phone's 12 or 24 hour setting. */
fun clockTime(context: Context, minutes: Int): String {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, minutes / 60)
        set(Calendar.MINUTE, minutes % 60)
    }
    return DateFormat.getTimeFormat(context).format(calendar.time)
}

/** "58 min" or "2 h 58 min". */
fun studyTime(context: Context, millis: Long): String {
    val minutes = (millis / 60_000).toInt()
    return if (minutes < 60) {
        context.getString(com.mosaddiqdev.studylock.R.string.minutes, minutes)
    } else {
        context.getString(com.mosaddiqdev.studylock.R.string.hours_minutes, minutes / 60, minutes % 60)
    }
}
