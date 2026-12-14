package io.github.andrianleah.lanternfish.iconpack.data

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.installApp
import java.io.File
import java.net.URLDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.yaml.snakeyaml.Yaml

/** The link a request's QR code holds, against the issue form it opens on GitHub. */
@RunWith(AndroidJUnit4::class)
class IconRequestTest {
    private fun app(label: String, pkg: String, activity: String = "$pkg.MainActivity") =
        LaunchableApp(pkg, label, activity, isSystem = false, isUpdatedSystem = false)

    private val kodi = app("Kodi", "org.xbmc.kodi", "org.xbmc.kodi.Splash")
    private val plex = app("Plex", "com.plexapp.android", "com.plexapp.plex.activities.SplashActivity")

    /** The issue form as GitHub reads it: `.github/ISSUE_TEMPLATE/icon-request.yml`, from the repository's root. */
    private val formFile = File("../.github/ISSUE_TEMPLATE/icon-request.yml")

    @Suppress("UNCHECKED_CAST")
    private val form: Map<String, Any?> by lazy {
        assertTrue("Missing ${formFile.path}", formFile.isFile)
        Yaml().load<Map<String, Any?>>(formFile.readText())
    }

    @Suppress("UNCHECKED_CAST")
    private val fields: List<Map<String, Any?>> get() = form["body"] as List<Map<String, Any?>>

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.part(name: String) = this[name] as Map<String, Any?>?

    /** The link's query, each parameter decoded once; a parameter given twice fails. */
    private fun query(url: String): Map<String, String> {
        val (base, query) = url.split("?", limit = 2)
        assertEquals("https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new", base)
        val pairs = query.split("&").map { it.split("=", limit = 2).let { (name, value) -> name to value } }
        assertEquals("A parameter is repeated: $query", pairs.size, pairs.map { it.first }.toSet().size)
        return pairs.associate { (name, value) -> name to URLDecoder.decode(value, "UTF-8") }
    }

    @Test
    fun requestUrlNamesTheTemplateAndFields() {
        val params = query(requestUrl(listOf(kodi, plex)))
        assertEquals(setOf("template", "title", "apps"), params.keys)

        // The template is this form, by its file name.
        assertEquals(formFile.name, params["template"])
        // GitHub fills a field from the parameter named after its id: every one the link sets is in the form.
        val ids = fields.mapNotNull { it["id"] as String? }.toSet()
        assertTrue("Unknown fields: ${params.keys - "template" - "title" - ids}", ids.containsAll(params.keys - "template" - "title"))
        val apps = fields.single { it["id"] == "apps" }
        assertEquals("textarea", apps["type"])
        assertEquals(true, apps.part("validations")?.get("required"))
        // The title the link sets starts the way the form's own does.
        assertTrue(params.getValue("title").startsWith(form["title"] as String))
    }

    /** Ruling 1: the form is English, whatever the TV's language. */
    @Test
    fun issueFormIsTheEnglishIconRequest() {
        assertEquals("Icon request", form["name"])
        assertTrue("A form needs a description", (form["description"] as String?).orEmpty().isNotBlank())
        assertEquals("Icon: ", form["title"])
        assertEquals(listOf("icon request"), form["labels"])
        assertEquals(
            listOf(Triple("apps", "Apps", true), Triple("note", "Notes", false)),
            fields.map { field ->
                assertEquals("textarea", field["type"])
                Triple(field["id"], field.part("attributes")?.get("label"), field.part("validations")?.get("required") == true)
            },
        )
    }

    @Test
    fun requestUrlListsOnlyTheChosenApps() {
        assertEquals(
            "https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new?template=icon-request.yml" +
                "&title=Icon%3A%20Kodi%2C%20Plex" +
                "&apps=Kodi%20%E2%80%94%20org.xbmc.kodi%2Forg.xbmc.kodi.Splash" +
                "%0APlex%20%E2%80%94%20com.plexapp.android%2Fcom.plexapp.plex.activities.SplashActivity",
            requestUrl(listOf(kodi, plex)),
        )
        val params = query(requestUrl(listOf(kodi, plex)))
        assertEquals("Icon: Kodi, Plex", params["title"])
        assertEquals(
            "Kodi — org.xbmc.kodi/org.xbmc.kodi.Splash\nPlex — com.plexapp.android/com.plexapp.plex.activities.SplashActivity",
            params["apps"],
        )
        assertEquals("Icon: Plex", query(requestUrl(listOf(plex)))["title"])
    }

    @Test
    fun requestUrlEncodesSpecialCharacters() {
        val apps = listOf(app("A&B", "com.example.ab"), app("C+D #1", "com.example.cd"), app("Più — Già", "com.example.piu"))
        val url = requestUrl(apps)
        // Plain ASCII, with nothing that ends a parameter early or reads as a space: `&` only between parameters.
        assertTrue("Not plain ASCII: $url", url.all { it.code in 0x21..0x7E })
        assertEquals(2, url.count { it == '&' })
        assertTrue("Unencoded # or +: $url", '#' !in url && '+' !in url)

        val params = query(url)
        assertEquals("Icon: A&B, C+D #1, Più — Già", params["title"])
        assertEquals(
            "A&B — com.example.ab/com.example.ab.MainActivity\n" +
                "C+D #1 — com.example.cd/com.example.cd.MainActivity\n" +
                "Più — Già — com.example.piu/com.example.piu.MainActivity",
            params["apps"],
        )
    }

    /** An app with a phone activity declared first and a TV one after it: the TV's own entry is the one asked for. */
    @Test
    fun requestUsesTheLeanbackActivity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.packageManager.installApp(
            "com.example.both",
            "Both",
            activities = arrayOf(
                "com.example.both.PhoneActivity" to Intent.CATEGORY_LAUNCHER,
                "com.example.both.TvActivity" to Intent.CATEGORY_LEANBACK_LAUNCHER,
            ),
        )
        val both = InstalledApps.query(context.packageManager).single { it.packageName == "com.example.both" }
        assertEquals("Both — com.example.both/com.example.both.TvActivity", query(requestUrl(listOf(both)))["apps"])
    }

    /** GitHub refuses a title over 256 characters: past that, the title names the first labels and counts the rest. */
    @Test
    fun longTitleIsCappedForGitHub() {
        val apps = (1..10).map { app("Streaming Provider Number %02d: Movies & TV".format(it), "com.example.long$it") }
        val params = query(requestUrl(apps))
        val title = params.getValue("title")
        assertTrue("${title.length} characters: $title", title.length <= 256)
        assertTrue(title, title.startsWith("Icon: Streaming Provider Number 01: Movies & TV, "))
        val more = Regex(" and (\\d+) more$").find(title)
        assertTrue("No count in: $title", more != null)
        // Every label named is the next one in order, and the count is the rest.
        val named = title.removePrefix("Icon: ").removeSuffix(more!!.value).split(", ")
        assertEquals(apps.take(named.size).map { it.label }, named)
        assertEquals(10 - named.size, more.groupValues[1].toInt())
        // The form's own field keeps all ten.
        assertEquals(10, params.getValue("apps").lines().size)
    }

    @Test
    fun titleWithRoomNamesEveryApp() {
        val apps = (1..10).map { app("App $it", "com.example.short$it") }
        assertEquals("Icon: " + apps.joinToString(", ") { it.label }, query(requestUrl(apps))["title"])
    }

    @Test
    fun titleAfterTheCapReadsLikeTheExample() {
        val apps = listOf(app("Netflix", "com.netflix.ninja"), app("Plex", "com.plexapp.android")) +
            (1..8).map { app("X".repeat(250) + it, "com.example.x$it") }
        assertEquals("Icon: Netflix, Plex and 8 more", query(requestUrl(apps))["title"])
    }

    @Test
    fun oneEnormousLabelStillFitsTheTitle() {
        val title = query(requestUrl(listOf(app("界".repeat(400), "com.example.huge"))))["title"]!!
        assertTrue("${title.length} characters", title.length <= 256)
        assertTrue(title, title.startsWith("Icon: 界"))
    }

    @Test
    fun requestUrlTakesOneToTenApps() {
        val apps = (1..MAX_REQUEST + 1).map { app("App $it", "com.example.app$it") }
        assertEquals(10, MAX_REQUEST)
        assertEquals(MAX_REQUEST, query(requestUrl(apps.take(MAX_REQUEST))).getValue("apps").lines().size)
        assertThrows(IllegalArgumentException::class.java) { requestUrl(apps) }
        assertThrows(IllegalArgumentException::class.java) { requestUrl(emptyList()) }
    }
}
