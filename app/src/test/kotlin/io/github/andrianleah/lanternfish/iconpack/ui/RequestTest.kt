package io.github.andrianleah.lanternfish.iconpack.ui

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.PackApp
import io.github.andrianleah.lanternfish.iconpack.data.LaunchableApp
import io.github.andrianleah.lanternfish.iconpack.data.requestUrl
import io.github.andrianleah.lanternfish.iconpack.installApp
import io.github.andrianleah.lanternfish.iconpack.installedVersion
import io.github.andrianleah.lanternfish.iconpack.readQr
import io.github.andrianleah.lanternfish.iconpack.realisticTenApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Requests in the real pack: the checks, the Request button, the cap and the QR sheet. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class RequestTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** Back presses that went past the pack, to the activity. */
    private var backsToActivity = 0

    /** Installs TV apps labelled "App 01", "App 02"… unless [labelOf] says otherwise, and returns them as the pack lists them. */
    private fun installApps(count: Int, labelOf: (Int) -> String = { "App %02d".format(it) }): List<LaunchableApp> = (1..count).map { n ->
        val pkg = "com.example.app%02d".format(n)
        val label = labelOf(n)
        rule.activity.packageManager.installApp(pkg, label, 0, "$pkg.MainActivity" to Intent.CATEGORY_LEANBACK_LAUNCHER)
        LaunchableApp(pkg, label, "$pkg.MainActivity", isSystem = false, isUpdatedSystem = false)
    }

    /** The pack, open on To draw once its list has loaded; focus is still on the sidebar. */
    private fun showToDraw(apps: List<LaunchableApp>) {
        // Added before the screen's own Back handlers, so it only sees what the pack lets through.
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.addCallback { backsToActivity++ } }
        val version = rule.activity.installedVersion()
        rule.setContent { PackTheme { PackApp(version) } }
        rule.waitForIdle()
        press(Key.DirectionDown)
        rule.waitUntil(5_000) { shown(PackTags.app(apps.first().packageName)) }
    }

    private fun shown(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun press(key: Key, times: Int = 1) = repeat(times) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun row(app: LaunchableApp) = rule.onNodeWithTag(PackTags.app(app.packageName))

    private val requestButton get() = rule.onNodeWithTag(PackTags.REQUEST)

    /** From the sidebar, checks the first [count] rows and leaves focus on the row after them. */
    private fun checkFirst(count: Int) {
        press(Key.DirectionRight)
        repeat(count) {
            press(Key.DirectionCenter)
            press(Key.DirectionDown)
        }
    }

    /** The link the sheet's QR code holds, read from the screen. */
    private fun sheetUrl(): String {
        val image = rule.onNodeWithTag(PackTags.QR).assertIsDisplayed().captureToImage().asAndroidBitmap()
        val pixels = IntArray(image.width * image.height)
        image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
        return readQr(pixels, image.width, image.height).text
    }

    /** Review focus 1: with 10 checked, OK on an 11th leaves it as it was, and the request holds exactly the 10. */
    @Test
    fun eleventhAppIsNotChecked() {
        val apps = installApps(11)
        showToDraw(apps)
        checkFirst(10)
        val eleventh = row(apps[10]).assertIsFocused()
        rule.onNodeWithText("At most 10 apps per request").assertDoesNotExist()

        press(Key.DirectionCenter)
        eleventh.assertIsOff()
        rule.onNodeWithText("At most 10 apps per request").assertIsDisplayed()

        press(Key.DirectionDown)
        requestButton.assertIsFocused()
        press(Key.DirectionCenter)
        rule.onNodeWithText("Request 10 icons").assertIsDisplayed()
        assertEquals(requestUrl(apps.take(10)), sheetUrl())
    }

    /**
     * A 10-app request with long, real-looking names, on a 720p UI (density 0.667): the sheet fits the screen, and the
     * code it draws reads back, with modules of whole pixels at least 2 wide.
     */
    @Test
    @Config(qualifiers = "w640dp-h360dp-xhdpi")
    fun tenLongAppsScanAtAFractionalDensity() {
        val apps = realisticTenApps
        apps.forEach { app ->
            rule.activity.packageManager.installApp(app.packageName, app.label, 0, app.activity to Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        showToDraw(apps.sortedBy { it.label })
        checkFirst(10)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Request 10 icons").assertIsDisplayed()
        rule.onNodeWithTag(PackTags.CLOSE).assertIsDisplayed().assertIsFocused()
        val qr = rule.onNodeWithTag(PackTags.QR).assertIsDisplayed()
        val image = qr.captureToImage().asAndroidBitmap()
        val density = rule.activity.resources.displayMetrics.widthPixels / 1920f
        assertEquals(0.667f, density, 0.001f)
        assertEquals(QR_CARD_DP * density, image.width.toFloat(), 1f)
        val url = sheetUrl()
        assertEquals(requestUrl(apps.sortedBy { it.label }), url)
        val modules = qrMatrix(url).size
        assertTrue("Modules of ${image.width / modules} px", image.width / modules >= 2)
    }

    @Test
    fun richiediNeedsAChoice() {
        val apps = installApps(2)
        showToDraw(apps)
        requestButton.assertIsDisplayed().assertIsNotEnabled().assertTextEquals("Request")

        // Focus can reach it, but OK opens nothing.
        press(Key.DirectionRight)
        press(Key.DirectionDown, times = 2)
        requestButton.assertIsFocused()
        press(Key.DirectionCenter)
        rule.onNodeWithTag(PackTags.REQUEST_SHEET).assertDoesNotExist()

        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        row(apps[1]).assertIsOn()
        press(Key.DirectionDown)
        requestButton.assertIsFocused().assertIsEnabled()
        press(Key.DirectionCenter)
        rule.onNodeWithTag(PackTags.REQUEST_SHEET).assertIsDisplayed()
        assertEquals(requestUrl(listOf(apps[1])), sheetUrl())
    }

    @Test
    fun sheetTitleCountsApps() {
        val apps = installApps(2)
        showToDraw(apps)
        checkFirst(1)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Request 1 icon").assertIsDisplayed()
        rule.onNodeWithText("Scan with your phone: GitHub opens the request already filled in. You need a GitHub account.")
            .assertIsDisplayed()

        press(Key.Back)
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Request 2 icons").assertIsDisplayed()
        assertEquals(requestUrl(apps), sheetUrl())
    }

    /** Close, and Back too, close the sheet and give focus back to Request; Back goes on as before. */
    @Test
    fun chiudiClosesTheSheet() {
        val apps = installApps(1)
        showToDraw(apps)
        checkFirst(1)
        press(Key.DirectionCenter)
        val close = rule.onNodeWithTag(PackTags.CLOSE).assertIsFocused().assertTextEquals("Close")
        // Focus stays in the sheet.
        listOf(Key.DirectionLeft, Key.DirectionUp, Key.DirectionDown, Key.DirectionRight).forEach {
            press(it)
            close.assertIsFocused()
        }

        press(Key.DirectionCenter)
        rule.onNodeWithTag(PackTags.REQUEST_SHEET).assertDoesNotExist()
        requestButton.assertIsFocused()

        press(Key.DirectionCenter)
        rule.onNodeWithTag(PackTags.REQUEST_SHEET).assertIsDisplayed()
        press(Key.Back)
        rule.onNodeWithTag(PackTags.REQUEST_SHEET).assertDoesNotExist()
        requestButton.assertIsFocused()
        assertEquals(0, backsToActivity)

        // Then Back returns to the sidebar, and from there it leaves the pack.
        press(Key.Back)
        rule.onNodeWithTag(PackTags.section(PackSection.TO_DRAW)).assertIsFocused()
        assertEquals(0, backsToActivity)
        press(Key.Back)
        assertEquals(1, backsToActivity)
    }

    /** Labels too long for even the largest code, as Chinese ones can be: the sheet says so instead of drawing one. */
    @Test
    fun requestTooLongForOneCodeSaysSo() {
        val apps = installApps(4) { "界".repeat(40) + " $it" }
        showToDraw(apps)
        checkFirst(4)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Request 4 icons").assertIsDisplayed()
        rule.onNodeWithText("This request is too long for one code: choose fewer apps.").assertIsDisplayed()
        rule.onNodeWithTag(PackTags.QR).assertDoesNotExist()
        rule.onNodeWithTag(PackTags.CLOSE).assertIsFocused()
    }

    /** Italian is the translation: the button, the sheet's title in both its forms, Close and the cap's hint. */
    @Test
    @Config(qualifiers = "it-w960dp-h540dp-xhdpi")
    fun requestItalianTranslationIsUsed() {
        val apps = installApps(11)
        showToDraw(apps)
        requestButton.assertTextEquals("Richiedi")
        checkFirst(1)
        press(Key.DirectionDown, times = 10)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Richiedi 1 icona").assertIsDisplayed()
        rule.onNodeWithTag(PackTags.CLOSE).assertTextEquals("Chiudi")
        rule.onNodeWithText("Inquadra con il telefono: GitHub apre la richiesta già compilata. Serve un account GitHub.")
            .assertIsDisplayed()
        press(Key.Back)

        // From Request back up to the second row, then check up to the tenth.
        press(Key.DirectionUp, times = 10)
        repeat(9) {
            press(Key.DirectionCenter)
            press(Key.DirectionDown)
        }
        press(Key.DirectionCenter)
        rule.onNodeWithText("Al massimo 10 app per richiesta").assertIsDisplayed()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Richiedi 10 icone").assertIsDisplayed()
    }
}
