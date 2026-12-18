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
