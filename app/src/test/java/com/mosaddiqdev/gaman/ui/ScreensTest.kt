package com.mosaddiqdev.gaman.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.github.takahirom.roborazzi.captureRoboImage
import com.mosaddiqdev.gaman.core.Plan
import com.mosaddiqdev.gaman.core.Timing
import com.mosaddiqdev.gaman.data.AppInfo
import com.mosaddiqdev.gaman.data.Profile
import com.mosaddiqdev.gaman.data.SessionState
import com.mosaddiqdev.gaman.data.Summary
import com.mosaddiqdev.gaman.lock.LockOverlay
import com.mosaddiqdev.gaman.ui.components.*
import com.mosaddiqdev.gaman.ui.screens.friend.*
import com.mosaddiqdev.gaman.ui.screens.home.*
import com.mosaddiqdev.gaman.ui.screens.lock.*
import com.mosaddiqdev.gaman.ui.screens.settings.*
import com.mosaddiqdev.gaman.ui.screens.setup.*
import com.mosaddiqdev.gaman.ui.theme.GamanTheme
import java.io.File
import java.time.LocalDate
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
    private fun shot(name: String, content: @Composable () -> Unit) =
        captureRoboImage("build/screens/$name.png") { GamanTheme { AppFrame(content) } }

    private fun sheet(name: String, content: @Composable () -> Unit) = shot(name) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            SheetBody { content() }
        }
    }

    /** The real launcher icons, supplied by the owner, sit in test resources as tiles. */
    private fun brand(name: String): ImageBitmap? =
        javaClass.getResourceAsStream("/icons/${name.lowercase().replace(' ', '-')}.png")?.use {
            android.graphics.BitmapFactory.decodeStream(it)?.asImageBitmap()
        }

    private fun icon(letter: String): ImageBitmap {
        val bitmap = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(36, 36, 39) }
        val canvas = Canvas(bitmap)
        canvas.drawRoundRect(0f, 0f, 80f, 80f, 24f, 24f, paint)
        paint.color = Color.rgb(239, 238, 235)
        paint.textSize = 36f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(letter, 40f, 53f, paint)
        return bitmap.asImageBitmap()
    }

    private fun app(name: String) = AppInfo(name.lowercase(), name, brand(name) ?: icon(name.take(1)))

    private val apps get() = listOf("PW", "YT Music", "Notion", "Instagram", "YouTube", "WhatsApp").map(::app)
    private val open get() = listOf("PW", "YT Music", "Notion", "Clock").map(::app)
    private val stays get() = apps.take(3)
    private val evening = Plan("a", "Physics revision", setOf("pw", "yt music", "notion"), Timing.Range(19 * 60, 21 * 60, setOf(1, 3, 5)))
    private val morning = Plan("m", "Morning reading", setOf("pw"), Timing.Range(6 * 60 + 45, 8 * 60, (1..7).toSet()))
    private val maths = Plan("b", "Maths", emptySet(), Timing.Length(60))
    private val profile = Profile("JEE", null, "I want that rank.")
    private val progress = Progress(58 * 60_000L, listOf(30, 50, 5, 20, 55, 10, 58).map { it * 60_000L }, 4, 20)
    // One evening runs through every picture: Physics revision, Friday 25 December, 7 to 9 PM.
    // The phone looks at it at 8:27 PM, with 32:08 left.
    private val start = java.time.LocalDate.of(2026, 12, 25).atTime(19, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val session = SessionState("Physics revision", setOf("pw", "yt music", "notion"), start + 7_200_000, 1_928_000, 7_200_000, null, 0, null)

    private fun home(
        name: String,
        ready: Boolean = true,
        progress: Progress = this.progress,
        holder: String? = "rahim",
        lost: String? = null,
        paused: List<String> = emptyList(),
        stays: List<AppInfo> = this.stays,
    ) = shot(name) {
        val next = if (holder == null) null else "Next: Physics revision, today 7:00 PM"
        HomeScreen(listOf(maths), 0, {}, {}, 45, {}, "5:58 PM", next, stays, {}, holder, lost, paused, {}, ready, {}, profile, progress, {}, {})
    }

    private val firstDay = Progress(0, List(7) { 0L }, 0, null)

    @Test fun s01Welcome() = shot("01-welcome") { WelcomeScreen({}) }
    @Test fun s01bWelcome() = shot("01b-welcome") { WelcomeScreen({}, 1) }
    @Test fun s01cWelcome() = shot("01c-welcome") { WelcomeScreen({}, 2) }
    @Test fun s02Username() = shot("02-username") { UsernameScreen("mosaddiq", false, null, {}, {}) }
    @Test fun s02bNameTaken() = shot("02b-name-taken") { UsernameScreen("rahim", false, "That name is taken.", {}, {}, {}) }
    @Test fun s03Permissions() = shot("03-permissions") { PermissionsPreview(true, true, true, false, false) }
    @Test fun s03bGreyed() = sheet("03b-greyed") { GreyedSheetContent {} }

    @Test fun s04Home() = home("04-home")
    @Test fun s04bFirstDay() = home("04b-home-first-day", ready = false, progress = firstDay, holder = null)
    @Test fun h1HomeNoHolder() = home("h1-home-no-holder", progress = firstDay, holder = null)
    @Test fun h4HolderLeft() = home("h4-holder-left", holder = null, lost = "rahim", paused = listOf("Physics revision", "Morning reading"))
    // Tight places: many apps, a narrow phone, large text.
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    @Test fun n04ManyApps() = home("n04-home-many-apps", stays = apps)
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    @Test fun n05ChosenDays() = shot("n05-edit-360") { EditSessionScreen(evening, emptyList(), false, { true }, "PW, YT Music, Notion", {}, {}, {}, {}, {}) }
    @Config(qualifiers = "w300dp-h640dp-xhdpi")
    @Test fun n08Locked() = shot("n08-locked-narrow") { LockedScreen(session.copy(remaining = 5_528_000), open, 2, true, "rahim", true, false, {}, {}, {}, {}, {}, {}, {}, {}) }
    @Test fun n08LargeText() {
        RuntimeEnvironment.setFontScale(2f)
        shot("n08-locked-large-text") { LockedScreen(session, open, 2, true, "abdurrahman_khan", false, false, {}, {}, {}, {}, {}, {}, {}, {}) }
    }

    @Test fun s04cSessions() = shot("04c-sessions") { SessionsScreen(listOf(morning, evening, maths), "a", {}, {}, {}) }
    @Test fun s05Edit() = shot("05-edit") { EditSessionScreen(evening, emptyList(), false, { true }, "PW, YT Music, Notion", {}, {}, {}, {}, {}) }
    @Test fun s05bNew() = shot("05b-new") { EditSessionScreen(Plan("n", "", stays.map { it.packageName }.toSet(), Timing.Length(60)), emptyList(), true, { true }, "PW, YT Music, Notion", {}, {}, {}, {}, {}) }
    @Test fun s05cTime() = sheet("05c-time") { TimeSheetContent("Start time", 19 * 60, {}, {}) }

    @Test fun s04dSessionsEmpty() = shot("04d-sessions-empty") { SessionsScreen(emptyList(), null, {}, {}, {}) }
    @Test fun s06bAppsLoading() = shot("06b-apps-loading") { PickerScreen("Stays open", "What do you need? Phone and clock always open.", null, emptySet(), null, {}, {}, {}) }
    @Test fun s06Apps() = shot("06-apps") { PickerScreen("Stays open", "What do you need? Phone and clock always open.", apps, setOf("pw", "yt music", "notion"), app("Snapchat"), {}, {}, {}, notify = setOf("pw", "notion")) }
    @Test fun s06cAppsMuted() = shot("06c-apps-muted") { PickerScreen("Stays open", "What do you need? Phone and clock always open.", apps, setOf("pw", "yt music", "notion"), app("Snapchat"), {}, {}, {}, notify = emptySet()) }
    @Test fun s07Offline() = shot("07-offline") { OfflineScreen({}, {}, {}) }
    @Test fun s08Locked() = shot("08-locked") { LockedScreen(session, open, 2, true, "rahim", false, false, {}, {}, {}, {}, {}, {}, {}, {}) }
    @Test fun s08bEnding() = shot("08b-ending") { LockedScreen(session.copy(endEarlyWait = 252_000), open, 2, true, null, false, false, {}, {}, {}, {}, {}, {}, {}, {}) }
    @Test fun s08cWaitOver() = shot("08c-wait-over") { LockedScreen(session.copy(endEarlyWait = 0), open, 2, true, null, false, false, {}, {}, {}, {}, {}, {}, {}, {}) }
    @Test fun s08dLong() = shot("08d-locked-long") { LockedScreen(session.copy(remaining = 5_528_000), open, 2, true, "rahim", true, false, {}, {}, {}, {}, {}, {}, {}, {}) }

    @Test fun s09Blocked() {
        val context = RuntimeEnvironment.getApplication()
        val overlay = LockOverlay(context)
        val view = overlay.build("Instagram", "Physics revision", 2, "“I want that rank.”", {}, {}, android.graphics.drawable.BitmapDrawable(context.resources, android.graphics.BitmapFactory.decodeStream(javaClass.getResourceAsStream("/icons/instagram.png"))))
        overlay.update(1_928_000, 7_200_000)
        fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
        view.measure(exactly(780), exactly(1688))
        view.layout(0, 0, 780, 1688)
        // It is not attached to a window here, so draw it into a picture ourselves.
        val picture = Bitmap.createBitmap(780, 1688, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        val file = File("build/screens/09-blocked.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun n09BlockedLargeText() {
        RuntimeEnvironment.setFontScale(2f)
        val context = RuntimeEnvironment.getApplication()
        val overlay = LockOverlay(context)
        val view = overlay.build("Instagram", "Physics revision", 2, "", {}, {}, android.graphics.drawable.ColorDrawable(Color.DKGRAY))
        overlay.update(1_928_000, 7_200_000)
        fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
        view.measure(exactly(720), exactly(1480))
        view.layout(0, 0, 720, 1480)
        val picture = Bitmap.createBitmap(720, 1480, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        val file = File("build/screens/n09-blocked-large-text.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun s10Done() = shot("10-done") { DoneScreen(Summary("Physics revision", 7_200_000, start, start + 7_200_000, 0), profile, Progress(178 * 60_000L, listOf(30, 50, 5, 20, 55, 10, 178).map { it * 60_000L }, 5, 20)) {} }

    @Test fun s02cRecovery() = shot("02c-recovery") { RecoveryScreen("K7MQ-4WXP-9DFH-2TNR", {}, {}, {}) }
    @Config(qualifiers = "w240dp-h560dp-xhdpi")
    @Test fun s02cNarrowest() = shot("02c-recovery-narrowest") { RecoveryScreen("K7MQ-4WXP-9DFH-2TNR", {}, {}, {}) }
    @Config(qualifiers = "w300dp-h640dp-xhdpi")
    @Test fun s02cNarrow() = shot("02c-recovery-narrow") { RecoveryScreen("K7MQ-4WXP-9DFH-2TNR", {}, {}, {}) }
    @Test fun s02dRecover() = shot("02d-recover") { RecoverScreen("mosaddiq", false, null, {}, {}) }
    private val invite = "https://mosaddiqdev.github.io/gaman/#invite=k3f9a2c47d1e"

    @Test fun h2Choose() = shot("h2-choose-holder") { ChooseHolderScreen(invite, null, {}, {}, {}, {}) }
    @Test fun h2bOffline() = shot("h2b-choose-holder-offline") { ChooseHolderScreen(null, "You’re offline. Check your connection, then try again.", {}, {}, {}, {}) }
    @Test fun h3Accepted() = shot("h3-accepted") { AcceptedScreen("rahim", {}, {}) }
    @Test fun h6Holder() = shot("h6-holder") { KeyHolderScreen("rahim", null, false, {}, {}) }
    @Test fun h7HolderLocked() = shot("h7-holder-locked") { KeyHolderScreen("rahim", null, true, {}, {}) }
    @Test fun s16Ask() = shot("16-ask") {
        AskScreen("rahim", AskDraft.start("instagram").copy(preset = 30, reason = "Sir posted today’s lecture there."), "instagram" to "Instagram", "", false, null, {}, {}, {}, {}, {})
    }
    @Test fun s17Code() = shot("17-code") { CodeScreen("Unlock", "rahim", "They can read it to you in person or on a call.", "Unlock", null, false, {}, {}) }
    @Test fun s17bWrong() = shot("17b-wrong-code") { CodeScreen("Unlock", "rahim", "They can read it to you in person or on a call.", "Unlock", "That code isn’t right.", false, {}, {}) }
    @Test fun s17cRemove() = shot("17c-remove") { CodeScreen("Change key holder", "rahim", "Your current holder goes first. With their code it happens now. Without it, in 24 hours.", "Remove now", null, false, {}, {}, "Remove in 24 hours") }

    @Test fun s18Pass() = shot("18-pass") { PassScreen(open, 1, "rahim", { _, _ -> }, {}) }
    @Test fun s19Settings() = shot("19-settings") { SettingsScreen("mosaddiq", "rahim", null, false, 2, "WhatsApp, Maps", "JEE", {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) }
    @Test fun s19cGoal() = shot("19c-goal") { GoalScreen(profile, {}) {} }
    @Test fun s19dDate() = sheet("19d-date") { DateSheetContent("Exam date", LocalDate.now().plusDays(20), LocalDate.now(), {}, {}) }
}
