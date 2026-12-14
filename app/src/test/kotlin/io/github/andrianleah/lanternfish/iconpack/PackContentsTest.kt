package io.github.andrianleah.lanternfish.iconpack

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element

/** Plain JVM checks on the files under `app/src/main`; Gradle runs unit tests from the module folder. */
class PackContentsTest {
    private val main = File("src/main")
    private val androidNs = "http://schemas.android.com/apk/res/android"

    private fun parse(file: File): Document {
        assertTrue("Missing ${file.path}", file.isFile)
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        return factory.newDocumentBuilder().parse(file)
    }

    private fun Element.attr(name: String): String = getAttributeNS(androidNs, name)

    /** Direct children only: `getElementsByTagName` would also return every descendant. */
    private fun Element.children(tag: String): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tag }

    private val manifest get() = parse(File(main, "AndroidManifest.xml")).documentElement
    private val application get() = manifest.children("application").single()

    private val svgStems: Set<String> =
        (File("../svg").listFiles() ?: emptyArray()).filter { it.extension == "svg" }.map { it.nameWithoutExtension }.toSet()

    @Test
    fun everyAppfilterDrawableExists() {
        val appfilter = parse(File(main, "res/xml/appfilter.xml")).documentElement
        val names = appfilter.children("item").map { it.getAttribute("drawable") }
        assertTrue("appfilter.xml has no items", names.isNotEmpty())
        for (name in names) {
            assertTrue("Missing drawable $name", File(main, "res/drawable/$name.xml").isFile)
        }
    }

    @Test
    fun manifestCarriesTheMarker() {
        val marker = application.children("meta-data")
            .single { it.attr("name") == "io.github.andrianleah.lanternfish.ICON_GLYPHS" }
        assertEquals("true", marker.attr("value"))
    }

    @Test
    fun themeActivityAnswersBothActions() {
        val activities = application.children("activity")
        val filters = activities.flatMap { activity -> activity.children("intent-filter").map { activity to it } }
        val actionsOf = { filter: Element -> filter.children("action").map { it.attr("name") }.toSet() }
        val categoriesOf = { filter: Element -> filter.children("category").map { it.attr("name") }.toSet() }

        for (action in listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")) {
            val answering = filters.filter { (_, f) -> action in actionsOf(f) }
            assertTrue("No filter for $action", answering.isNotEmpty())
            for ((activity, f) in answering) {
                assertEquals("true", activity.attr("exported"))
                assertTrue("DEFAULT missing for $action", "android.intent.category.DEFAULT" in categoriesOf(f))
            }
        }
        val answeringBoth = activities.filter { activity ->
            val actions = activity.children("intent-filter").flatMap { actionsOf(it) }
            "org.adw.launcher.THEMES" in actions && "com.novalauncher.THEME" in actions
        }
        assertEquals(1, answeringBoth.size)

        val forbidden = setOf("android.intent.category.LAUNCHER", "android.intent.category.LEANBACK_LAUNCHER")
        for ((_, f) in filters) {
            assertTrue("A launcher category is declared", categoriesOf(f).intersect(forbidden).isEmpty())
        }
    }

    @Test
    fun manifestRequestsNoPermissions() {
        assertTrue("uses-permission declared", manifest.children("uses-permission").isEmpty())
        assertTrue("uses-permission-sdk-23 declared", manifest.children("uses-permission-sdk-23").isEmpty())
    }

    @Test
    fun drawableFolderHoldsOnlyGeneratedIcons() {
        assertTrue("No svg/ stems found", svgStems.isNotEmpty())
        val files = File(main, "res/drawable").listFiles().orEmpty()
        for (file in files) {
            assertTrue("${file.name} is not named after an svg/ stem", file.extension == "xml" && file.nameWithoutExtension in svgStems)
        }
    }
}
