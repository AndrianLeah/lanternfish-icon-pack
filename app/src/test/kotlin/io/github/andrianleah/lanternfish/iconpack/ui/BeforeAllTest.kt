package io.github.andrianleah.lanternfish.iconpack.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.FakeReports
import io.github.andrianleah.lanternfish.iconpack.FakeReports.Companion.CRASHED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The report of a crash comes before the pack, or doesn't come at all. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class BeforeAllTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** How often the pack was made: what crashed may be what comes first in it, so it must not have begun. */
    private var made = 0

    private fun show(reports: FakeReports) = rule.setContent {
        PackTheme {
            BeforeAll(reports) {
                SideEffect { made++ }
                Box(Modifier.testTag("pack"))
            }
        }
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun assertPack() = rule.onNodeWithTag("pack").assertExists().let { }
    private fun assertNoPage() = rule.onNodeWithText(TITLE).assertDoesNotExist()

    @Test
    fun withNothingWaitingThePackIsThereInTheFirstFrame() {
        rule.mainClock.autoAdvance = false
        show(FakeReports(waiting = false))
        assertPack()
        assertNoPage()
    }

    @Test
    fun thePackHasntBegunUntilContinue() {
        val reports = FakeReports(waiting = true)
        show(reports)
        rule.waitForIdle()
        assertEquals(0, made)
        assertNoPage()

        reports.found.complete(CRASHED)
        rule.waitForIdle()
        rule.onNodeWithText(TITLE).assertExists()
        assertEquals(setOf(CRASHED), reports.shown)
        assertTrue("Android may make the screen again", reports.left.isEmpty())
        assertEquals(0, made)

        press(Key.DirectionCenter)
        assertPack()
        assertNoPage()
        assertEquals(listOf(CRASHED), reports.left)
    }

    @Test
    fun backGoesOnToThePackToo() {
        val reports = FakeReports(waiting = true)
        reports.found.complete(CRASHED)
        show(reports)
        rule.waitForIdle()
        press(Key.Back)
        assertPack()
        assertEquals(listOf(CRASHED), reports.left)
    }

    /** Or the next start would take it for a page that failed, and keep the next crash to itself. */
    @Test
    fun itIsLeftEvenBeforeItsCodeIsDrawn() {
        val reports = FakeReports(waiting = true)
        reports.found.complete(CRASHED)
        rule.mainClock.autoAdvance = false
        show(reports)
        repeat(20) { if (rule.onAllNodesWithText(TITLE).fetchSemanticsNodes().isEmpty()) rule.mainClock.advanceTimeByFrame() }
        rule.onNodeWithText(TITLE).assertExists()
        assertTrue("it can't have been drawn yet", reports.shown.isEmpty())
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(listOf(CRASHED), reports.left)
    }

    @Test
    fun withNothingToShowAfterAllItGoesOn() {
        val reports = FakeReports(waiting = true)
        show(reports)
        reports.found.complete(null)
        rule.waitForIdle()
        assertPack()
        assertNoPage()
        assertTrue(reports.shown.isEmpty())
    }

    private companion object {
        const val TITLE = "Lanternfish Icon Pack\nclosed unexpectedly"
    }
}
