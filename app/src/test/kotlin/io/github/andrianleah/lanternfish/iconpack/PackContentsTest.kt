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
    private fun Element.children(): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>()

    private fun Element.children(tag: String): List<Element> = children().filter { it.tagName == tag }

    /** The actions and categories of an intent filter, or of a `<queries>` intent. */
    private fun Element.actions(): Set<String> = children("action").map { it.attr("name") }.toSet()
    private fun Element.categories(): Set<String> = children("category").map { it.attr("name") }.toSet()

    private val manifest get() = parse(File(main, "AndroidManifest.xml")).documentElement
    private val application get() = manifest.children("application").single()

    private fun activity(name: String): Element = application.children("activity").single { it.attr("name") == name }

    private val launcherCategories = setOf(LAUNCHER, LEANBACK_LAUNCHER)

    private companion object {
        const val MAIN = "android.intent.action.MAIN"
        const val LAUNCHER = "android.intent.category.LAUNCHER"
        const val LEANBACK_LAUNCHER = "android.intent.category.LEANBACK_LAUNCHER"
    }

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

        for (action in listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")) {
            val answering = filters.filter { (_, f) -> action in f.actions() }
            assertTrue("No filter for $action", answering.isNotEmpty())
            for ((activity, f) in answering) {
                assertEquals("true", activity.attr("exported"))
                assertTrue("DEFAULT missing for $action", "android.intent.category.DEFAULT" in f.categories())
            }
        }
        val answeringBoth = activities.filter { activity ->
            val actions = activity.children("intent-filter").flatMap { it.actions() }
            "org.adw.launcher.THEMES" in actions && "com.novalauncher.THEME" in actions
        }
        assertEquals(".ThemeActivity", answeringBoth.single().attr("name"))
    }

    /** Launcher discovery only: the app row's entry is MainActivity. */
    @Test
    fun themeActivityHasNoLauncherCategory() {
        for (filter in activity(".ThemeActivity").children("intent-filter")) {
            assertTrue("A launcher category is declared", filter.categories().intersect(launcherCategories).isEmpty())
        }
    }

    @Test
    fun mainActivityIsLaunchable() {
        val activity = activity(".MainActivity")
        assertEquals("true", activity.attr("exported"))
        val categories = activity.children("intent-filter").filter { MAIN in it.actions() }.flatMap { it.categories() }
        assertTrue("Launcher categories missing: $categories", categories.containsAll(launcherCategories))

        assertEquals("@drawable/banner", activity.attr("banner"))
        val banner = parse(File(main, "res/drawable-anydpi/banner.xml")).documentElement
        assertEquals("vector", banner.tagName)
        assertEquals("320dp", banner.attr("width"))
        assertEquals("180dp", banner.attr("height"))
    }

    /** To draw reads the launchable apps; nothing broader. */
    @Test
    fun queriesAskOnlyForLaunchers() {
        val entries = manifest.children("queries").single().children()
        assertTrue("Only intents may be queried", entries.all { it.tagName == "intent" })
        for (intent in entries) {
            assertTrue("A query intent holds more than an action and categories", intent.children().all { it.tagName in setOf("action", "category") })
        }
        assertEquals(2, entries.size)
        assertEquals(
            setOf(setOf(MAIN) to setOf(LEANBACK_LAUNCHER), setOf(MAIN) to setOf(LAUNCHER)),
            entries.map { it.actions() to it.categories() }.toSet(),
        )
        val permissions = manifest.children("uses-permission").map { it.attr("name") }
        assertTrue("QUERY_ALL_PACKAGES requested", "android.permission.QUERY_ALL_PACKAGES" !in permissions)
    }

    /**
     * English is the default and Italian the translation: the same strings and plurals, nothing missing on either
     * side. A plural's quantities follow each language's own rules, so only `one` and `other` are required of both.
     */
    @Test
    fun everyStringHasAnItalianTranslation() {
        fun resources(folder: String) = parse(File(main, "res/$folder/strings.xml")).documentElement
        fun strings(folder: String): Map<String, String> =
            resources(folder).children("string").associate { it.getAttribute("name") to it.textContent }
        fun plurals(folder: String): Map<String, Map<String, String>> =
            resources(folder).children("plurals").associate { plural ->
                plural.getAttribute("name") to plural.children("item").associate { it.getAttribute("quantity") to it.textContent }
            }
        val placeholders = { text: String -> Regex("%\\d+\\$[a-z]").findAll(text).map { it.value }.toSortedSet() }

        val english = strings("values")
        val italian = strings("values-it")
        assertTrue("values/strings.xml has no strings", english.isNotEmpty())
        assertEquals(english.keys, italian.keys)
        for ((name, text) in italian) {
            assertTrue("$name is empty in Italian", text.isNotBlank())
            assertEquals("$name placeholders", placeholders(english.getValue(name)), placeholders(text))
        }

        val englishPlurals = plurals("values")
        val italianPlurals = plurals("values-it")
        assertEquals(englishPlurals.keys, italianPlurals.keys)
        for ((name, items) in englishPlurals + italianPlurals.mapKeys { "it:${it.key}" }) {
            assertTrue("$name lacks one or other", items.keys.containsAll(setOf("one", "other")))
            val other = englishPlurals.getValue(name.removePrefix("it:")).getValue("other")
            for ((quantity, text) in items) {
                assertTrue("$name $quantity is empty", text.isNotBlank())
                assertEquals("$name $quantity placeholders", placeholders(other), placeholders(text))
            }
        }
    }

    @Test
    fun manifestRequestsOnlyTheUpdatersPermissions() {
        assertEquals(
            setOf("android.permission.INTERNET", "android.permission.REQUEST_INSTALL_PACKAGES"),
            manifest.children("uses-permission").map { it.attr("name") }.toSet(),
        )
        assertTrue("uses-permission-sdk-23 declared", manifest.children("uses-permission-sdk-23").isEmpty())
        val receiver = application.children("receiver").single()
        assertEquals(".update.UpdateInstallReceiver", receiver.attr("name"))
        assertEquals("false", receiver.attr("exported"))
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
