package io.github.andrianleah.lanternfish.iconpack.ui

import android.content.Context
import android.graphics.Bitmap
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.FakeReports
import io.github.andrianleah.lanternfish.iconpack.FakeReports.Companion.CRASHED
import io.github.andrianleah.lanternfish.iconpack.FakeReports.Companion.NOTHING_CRASHED
import io.github.andrianleah.lanternfish.iconpack.PackApp
import io.github.andrianleah.lanternfish.iconpack.readQr
import io.github.andrianleah.lanternfish.iconpack.report.Report
import java.io.File
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The code that takes a report to a phone, after a crash and from About; the places are those of the page "Crash reports" of the drawings. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class ReportPageTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val zone = TimeZone.getDefault()
    private var shown = 0
    private var left = 0

    @Before
    fun inItaly() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
        Settings.System.putString(ApplicationProvider.getApplicationContext<Context>().contentResolver, Settings.System.TIME_12_24, "24")
    }

    @After
    fun asItWas() = TimeZone.setDefault(zone)

    private fun show(report: Report, afterCrash: Boolean) {
        rule.setContent { PackTheme { ReportPage(report, afterCrash, onShown = { shown++ }, onLeave = { left++ }) } }
        rule.waitForIdle()
    }

    /** The pack, open on About. */
    private fun showAbout(reports: FakeReports) {
        rule.setContent { PackTheme { PackApp("1.2.0", reports = reports) } }
        rule.waitForIdle()
        repeat(3) { press(Key.DirectionDown) }
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun assertPlace(x: Float, top: Float, text: String) {
        val bounds = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot
        assertEquals("$text left", x, bounds.left, 1f)
        assertEquals("$text top", top, bounds.top, 1f)
    }

    private fun assertCode(report: Report) {
        val code = rule.onNodeWithTag(PackTags.QR)
        assertEquals(Rect(1024f, 152f, 1800f, 928f), code.fetchSemanticsNode().boundsInRoot)
        val image = code.captureToImage().asAndroidBitmap()
        val pixels = IntArray(image.width * image.height).also { image.getPixels(it, 0, image.width, 0, 0, image.width, image.height) }
        assertEquals(report.link, readQr(pixels, image.width, image.height).text)
    }

    /** Kept in `build/pictures`, to look at beside the drawing. */
    private fun picture(name: String) = File("build/pictures/$name.png").apply { parentFile!!.mkdirs() }.outputStream().use {
        rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
    }

    @Test
    fun afterACrashItSaysSoAndWhatToDoWithTheCode() {
        show(CRASHED, afterCrash = true)
        picture("report-after-a-crash")
        assertPlace(120f, 340f, "Lanternfish Icon Pack\nclosed unexpectedly")
        rule.onNodeWithText("Scan the code with your phone, read the report there and choose how to send it.").assertExists()
        rule.onNodeWithText("Nothing is sent until you do. The report never names your apps.").assertExists()
        rule.onNodeWithTag(PackTags.CLOSE).assert(hasText("Continue")).assertIsFocused()
        assertEquals(1, shown)
        assertCode(CRASHED)
    }

    @Test
    @Config(qualifiers = "it-w960dp-h540dp-xhdpi")
    fun itSpeaksItalianToo() {
        show(CRASHED, afterCrash = true)
        picture("report-in-italian")
        rule.onNodeWithText("Lanternfish Icon Pack\nsi è chiuso all’improvviso").assertExists()
        rule.onNodeWithText("Non parte niente finché non lo invii tu. Il rapporto non nomina le tue app.").assertExists()
        rule.onNodeWithTag(PackTags.CLOSE).assert(hasText("Continua"))
    }

    @Test
    fun okLeavesItAndNoOtherKeyTakesTheFocusFromTheButton() {
        show(CRASHED, afterCrash = true)
        listOf(Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown).forEach {
            press(it)
            rule.onNodeWithTag(PackTags.CLOSE).assertIsFocused()
        }
        assertEquals(0, left)
        press(Key.DirectionCenter)
        assertEquals(1, left)
    }

    @Test
    fun aboutSaysWhenTheLastCrashWasAndOpensItsReport() {
        val reports = FakeReports(last = CRASHED)
        showAbout(reports)
        press(Key.DirectionRight)
        val row = rule.onNodeWithTag(PackTags.REPORT)
        row.assertIsFocused().assert(hasText("Report a problem")).assert(hasText("Last crash: Dec 28, 21:14"))
        picture("about")
        press(Key.DirectionCenter)
        picture("report-from-about")
        rule.onNodeWithText("It is about the crash of December 28 at 21:14. It never names your apps.").assertExists()
        rule.onNodeWithText("Scan the code with your phone, read the report there and choose how to send it.").assertExists()
        assertCode(CRASHED)
        assertEquals("it needn't show by itself any more", setOf(CRASHED), reports.shown)

        rule.onNodeWithTag(PackTags.CLOSE).assert(hasText("Close")).assertIsFocused()
        press(Key.DirectionCenter)
        rule.onNodeWithTag(PackTags.QR).assertDoesNotExist()
        row.assertIsFocused()
    }

    @Test
    fun withoutACrashAboutOffersTheVersionAndTheTvAndBackClosesIt() {
        val reports = FakeReports()
        showAbout(reports)
        press(Key.DirectionRight)
        val row = rule.onNodeWithTag(PackTags.REPORT)
        row.assertIsFocused().assert(hasText("Report a problem")).assert(!hasText("Last crash", substring = true))
        press(Key.DirectionCenter)
        picture("report-without-a-crash")
        rule.onNodeWithText("Scan the code with your phone, write what is wrong there and choose how to send it.").assertExists()
        rule.onNodeWithText("It has the pack’s version and this TV’s model, and never names your apps.").assertExists()
        assertCode(NOTHING_CRASHED)
        assertEquals(emptySet<Report>(), reports.shown)
        press(Key.Back)
        rule.onNodeWithTag(PackTags.QR).assertDoesNotExist()
        row.assertIsFocused()
    }
}
