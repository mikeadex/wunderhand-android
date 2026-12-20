package com.wunderhand.app

import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wunderhand.app.app.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

/**
 * Different hours on some dates, for real: a period set in Shop → Working
 * hours, seen in the list under the week, changed and taken away — against
 * chairtime's dev server on this Mac (port 3100, reached from the emulator as
 * 10.0.2.2) and its seeded shop.
 *
 * ```
 * ./gradlew :app:connectedMinifiedAndroidTest -Pminified \
 *   -Pandroid.testInstrumentationRunnerArguments.class=com.wunderhand.app.DatedHoursScreenTest
 * ```
 *
 * One test, for the reason [DiaryTest] has one: each would sign in again, and
 * chairtime limits how often anybody may. It gives whoever signs in different
 * hours for today and takes them away, so the shop ends as it began; if it
 * stops half way, the period it left is the one whose name starts with
 * [note], and the run after that is skipped rather than made to guess whose
 * it is.
 *
 * `-Pandroid.testInstrumentationRunnerArguments.shots=1` keeps pictures of the
 * form and the list in the emulator's Download folder
 * (`adb pull /sdcard/Download/wh-dated-hours-list.png`).
 */
@RunWith(AndroidJUnit4::class)
class DatedHoursScreenTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    private val args = InstrumentationRegistry.getArguments()
    private val email = args.getString("email") ?: "kit@fold.example"
    private val password = args.getString("password") ?: "chairtime-demo-1"
    private val shots = args.getString("shots") != null

    private val note = "ZZ App dated hours Android"
    /** The form's own dates: today, where the seeded shop is. Sunday is 0, as chairtime counts. */
    private val weekday = LocalDate.now(ZoneId.of("Europe/London")).dayOfWeek.value % 7

    private fun tagStartsWith(prefix: String) = SemanticsMatcher("test tag starts with $prefix") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }

    private fun isOnScreen(tag: String) = app.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    private fun waitFor(tag: String) = app.waitUntil(20_000) { isOnScreen(tag) }

    private fun SemanticsNode.tag() = config.getOrNull(SemanticsProperties.TestTag).orEmpty()
    private fun SemanticsNode.words(): String =
        (config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + children.map { it.words() }).joinToString(" ")

    /** The periods in the list, by their tags. */
    private fun periods() = app.onAllNodes(tagStartsWith("datedPeriod-"), useUnmergedTree = true).fetchSemanticsNodes()
    private fun ours() = periods().firstOrNull { note in it.words() }

    /** A picture of the screen, kept on the emulator. Only when asked for, and never a reason to fail. */
    private fun shot(name: String) {
        if (!shots) return
        app.waitForIdle()
        runCatching {
            val out = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("screencap -p /sdcard/Download/wh-dated-hours-$name.png")
            ParcelFileDescriptor.AutoCloseInputStream(out).use { it.readBytes() }
        }
    }

    private fun openHours() {
        app.onNodeWithTag("tab-Shop").performClick()
        // Where the tab was left: the index, or — on a phone, coming back — the page itself.
        app.waitUntil(20_000) { isOnScreen("shopHours") || isOnScreen("hours-heading") }
        if (!isOnScreen("hours-heading")) app.onNodeWithTag("shopHours").performScrollTo().performClick()
        waitFor("hours-heading")
        waitFor("datedAdd")
    }

    private fun openOurs() {
        app.onNodeWithTag(checkNotNull(ours()).tag(), useUnmergedTree = true).performScrollTo().performClick()
        waitFor("datedHours-heading")
        app.onNodeWithTag("datedHours-heading").assertTextContains("Change these hours")
    }

    @Test fun setsDifferentHoursSeesThemListedChangesThemAndTakesThemAway() {
        try { setsSeesChangesAndTakesAway() } catch (stopped: Throwable) { shot("stopped"); throw stopped }
    }

    private fun setsSeesChangesAndTakesAway() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(app.activity.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        app.waitUntil(20_000) { isOnScreen("signIn") || isOnScreen("diaryHeading") }
        if (isOnScreen("signIn")) {
            app.onNodeWithTag("email").performTextReplacement(email)
            app.onNodeWithTag("password").performTextReplacement(password)
            app.onNodeWithTag("signIn").performClick()
        }
        waitFor("diaryHeading")

        // Shop → Working hours: the list is under the week.
        openHours()
        assumeTrue("a run that stopped half way left its period behind: remove the different hours called \"$note\" first", ours() == null)
        val before = periods().map { it.tag() }.toSet()
        app.onNodeWithTag("datedHeading").performScrollTo().assertTextContains("Different hours on some dates")

        // The form as it opens: today, one day, so one row. Only what it is for is typed.
        app.onNodeWithTag("datedAdd").performScrollTo().performClick()
        waitFor("datedHours-heading")
        app.onNodeWithTag("datedHours-heading").assertTextContains("Different hours")
        assertTrue("one day's hours need no \"every day\"", !isOnScreen("datedSame"))
        app.onNodeWithTag("field-datedNote").performScrollTo().performTextReplacement(note)
        app.onNodeWithTag("field-datedNote").performImeAction()
        app.waitForIdle()
        // Today may be a day the seeded week does not work: hours for it are what this is for.
        val day = app.onNodeWithTag("dated-day-$weekday").performScrollTo()
        if (day.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ToggleableState) != ToggleableState.On) day.performClick()
        app.waitUntil(10_000) { isOnScreen("dated-opens-$weekday") }
        shot("form")
        app.onNodeWithTag("datedHours-save").assertTextContains("Save these hours")
        app.onNodeWithTag("datedHours-save").performClick()

        // Saved: the form closes, and the list it came from has one line more — on now, with its name.
        app.waitUntil(30_000) { isOnScreen("datedProblem") || (isOnScreen("datedNotice") && ours() != null) }
        assertTrue("chairtime refused the hours", !isOnScreen("datedProblem"))
        app.onNodeWithTag("datedNotice").assertTextContains("Hours saved")
        val line = checkNotNull(ours())
        assertEquals("one line more than there was", before + line.tag(), periods().map { it.tag() }.toSet())
        assertTrue("today is in it: ${line.words()}", "On now" in line.words())
        app.onNodeWithTag(line.tag(), useUnmergedTree = true).performScrollTo()
        shot("list")

        // Changed: the same form, as the period stands, under its other name.
        openOurs()
        assertTrue("whose it is cannot be changed", !isOnScreen("datedEveryone"))
        app.onNodeWithTag("field-datedNote").performScrollTo().assertTextContains(note)
        app.onNodeWithTag("field-datedNote").performTextReplacement("$note 2")
        app.onNodeWithTag("field-datedNote").performImeAction()
        app.waitForIdle()
        app.onNodeWithTag("datedHours-save").assertTextContains("Save changes")
        app.onNodeWithTag("datedHours-save").performClick()
        app.waitUntil(30_000) { isOnScreen("datedProblem") || (isOnScreen("datedNotice") && ours()?.words()?.contains("$note 2") == true) }
        assertTrue("chairtime refused the change", !isOnScreen("datedProblem"))
        app.onNodeWithTag("datedNotice").assertTextContains("Hours changed")

        // Taken away where it was set: asked about first, and the list is as it was found.
        openOurs()
        app.onNodeWithTag("datedRemove").performScrollTo().performClick()
        app.onNodeWithTag("confirm").assertTextContains("Remove them")
        app.onNodeWithTag("confirm").performClick()
        app.waitUntil(30_000) { isOnScreen("datedNotice") && ours() == null }
        app.onNodeWithTag("datedNotice").assertTextContains("Hours removed")
        assertEquals("the periods there were before", before, periods().map { it.tag() }.toSet())
        shot("list-after")

        signOut()
    }

    private fun signOut() {
        app.onNodeWithTag("tab-Shop").performClick()
        if (!isOnScreen("signOut") && isOnScreen("hours-close")) app.onNodeWithTag("hours-close").performScrollTo().performClick()
        waitFor("signOut")
        app.onNodeWithTag("signOut").performScrollTo().performClick()
        app.onNodeWithTag("confirm").performClick()
        waitFor("signIn")
    }
}
