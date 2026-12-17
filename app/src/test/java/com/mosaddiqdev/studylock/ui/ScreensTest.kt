package com.mosaddiqdev.studylock.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.github.takahirom.roborazzi.captureRoboImage
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.core.Plan
import com.mosaddiqdev.studylock.core.Timing
import com.mosaddiqdev.studylock.data.AppInfo
import com.mosaddiqdev.studylock.data.Permissions
import com.mosaddiqdev.studylock.data.Profile
import com.mosaddiqdev.studylock.data.SessionState
import com.mosaddiqdev.studylock.data.Summary
import com.mosaddiqdev.studylock.lock.LockOverlay
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Photographs each screen, numbered as in the design. The sample apps and times
 * here exist only for these pictures.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
class ScreensTest {
    private val HOLDER = "rahim"

    private fun shot(name: String, content: @Composable () -> Unit) =
        captureRoboImage("build/screens/$name.png") { StudyLockTheme { AppFrame(content) } }

    private fun icon(letter: String): ImageBitmap {
        val bitmap = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(28, 28, 30) }
        val canvas = Canvas(bitmap)
        canvas.drawRoundRect(0f, 0f, 80f, 80f, 24f, 24f, paint)
        paint.color = Color.rgb(239, 238, 235)
        paint.textSize = 36f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(letter, 40f, 53f, paint)
        return bitmap.asImageBitmap()
    }

    private fun app(name: String) = AppInfo(name.lowercase(), name, icon(name.take(1)))

    private val apps get() = listOf("Instagram", "Lecture", "Music", "Notes").map(::app)
    private val open get() = apps.drop(1)
    private val evening = Plan("a", "Physics revision", setOf("lecture", "music", "notes"), Timing.Range(19 * 60, 21 * 60, setOf(1, 3, 5)))

    @Test fun s01Welcome() = shot("01-welcome") { WelcomeScreen {} }

    @Test fun s02Username() = shot("02-username") { UsernameScreen("mosaddiq") {} }

    @Test fun s03Permissions() = shot("03-permissions") {
        PermissionsScreen(Permissions(true, true, true, false, false, false), R.string.next) {}
    }

    @Test fun s04Home() = shot("04-home") {
        HomeScreen(
            sessionName = "Physics revision",
            minutes = 45,
            onMinutes = {},
            profile = Profile("JEE", null, "I want that rank."),
            progress = Progress(80 * 60_000L, 3, 34),
            allowedCount = 3,
            allowedNames = "Lecture, Music, Notes",
            nextScheduled = null,
            ready = true,
            holder = null,
            onFriends = {},
            onSessions = {},
            onApps = {},
            onSettings = {},
            onPermissions = {},
            onLock = {},
        )
    }

    @Test fun s05NewSession() = shot("05-new-session") {
        EditSessionScreen(evening, emptyList(), true, "Lecture, Music, Notes", {}, {}, {}, {})
    }

    @Test fun s06Apps() = shot("06-apps") {
        PickerScreen(
            title = "What do you need?",
            help = "Phone and clock always open.",
            apps = apps,
            chosen = setOf("lecture", "music", "notes"),
            locked = app("Settings"),
            onChange = {},
            onDone = {},
        )
    }

    @Test fun s07Offline() = shot("07-offline") { OfflineScreen(onLock = {}, onSkip = {}) }

    @Test fun s08Running() = shot("08-running") {
        val session = SessionState(
            name = "Physics revision",
            apps = setOf("lecture", "music", "notes"),
            endsAt = 1_800_000_000_000,
            remaining = 1_928_000,
            length = 7_200_000,
            passApp = null,
            passRemaining = 0,
            endEarlyWait = null,
        )
        RunningScreen(session, open, 2, true, HOLDER, false, false, {}, {}, {}, {}, {}, {}, {}, {})
    }

    @Test fun s09Blocked() {
        val context = RuntimeEnvironment.getApplication()
        val overlay = LockOverlay(context)
        val view = overlay.build("Instagram", "Physics revision", 2, "I want that rank.", {}, {})
        overlay.update(1_928_000, 2_700_000)
        fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
        view.measure(exactly(780), exactly(1688))
        view.layout(0, 0, 780, 1688)
        // It is not attached to a window here, so draw it into a picture ourselves.
        val picture = Bitmap.createBitmap(780, 1688, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        val file = File("build/screens/09-blocked.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun s10Done() = shot("10-done") {
        DoneScreen(Summary("Physics revision", 7_200_000, 1_800_000_000_000, 1_800_007_200_000, 0)) {}
    }

    @Test fun s08RunningLong() = shot("08-running-long") {
        val session = SessionState("Physics revision", emptySet(), 1_800_000_000_000, 5_528_000, 7_200_000, null, 0, null)
        RunningScreen(session, open, 2, true, null, false, false, {}, {}, {}, {}, {}, {}, {}, {})
    }

    @Test fun extraSessions() = shot("extra-sessions") {
        SessionsScreen(listOf(evening, Plan("b", "Maths practice", emptySet(), Timing.Length(60))), null, {}, {}, {}, {})
    }

    @Test fun extraGoal() = shot("extra-goal") { GoalScreen(Profile("JEE", null, "I want that rank.")) {} }

    @Test fun s11Friends() = shot("11-friends") { FriendsScreen("rahim", null, false, null, {}, {}) }

    @Test fun s16Ask() = shot("16-ask") {
        val draft = AskDraft.start("instagram").copy(preset = 30, reason = "Sir posted today’s lecture there.")
        AskScreen("rahim", draft, "instagram" to "YouTube", "", false, null, {}, {}, {}, {}, {})
    }

    @Test fun s17Code() = shot("17-code") {
        CodeScreen("rahim", "They can read it to you in person or on a call.", "Unlock", null, false, {}, {})
    }

    @Test fun s18Pass() = shot("18-pass") { PassScreen(open, 1, "rahim", { _, _ -> }, {}) }

    @Test fun s19Settings() = shot("19-settings") {
        SettingsScreen("mosaddiq", 2, false, "WhatsApp, Maps", "JEE", "rahim", null, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}
