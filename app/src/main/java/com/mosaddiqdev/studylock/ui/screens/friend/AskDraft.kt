package com.mosaddiqdev.studylock.ui.screens.friend

import java.io.Serializable
import java.time.LocalTime

/** What is being asked for. Serializable, so it survives rotation and a trip to choose apps. */
data class AskDraft(
    val apps: ArrayList<String>,
    val from: Int,
    val to: Int,
    val everything: Boolean = false,
    val time: Int = PRESET,
    val preset: Int = 15,
    val typed: String = "",
    val reason: String = "",
) : Serializable {
    val minutes get() = when (time) {
        TYPED -> typed.toIntOrNull() ?: 0
        RANGE -> (to - from + 24 * 60) % (24 * 60)
        else -> preset
    }

    val ready get() = (everything || apps.isNotEmpty()) && minutes in 1..720 && reason.isNotBlank()

    companion object {
        const val PRESET = 0
        const val TYPED = 1
        const val RANGE = 2

        fun start(lastBlocked: String?): AskDraft {
            val hour = (LocalTime.now().hour + 1) % 24 * 60
            return AskDraft(ArrayList(listOfNotNull(lastBlocked)), hour, (hour + 30) % (24 * 60))
        }
    }
}
