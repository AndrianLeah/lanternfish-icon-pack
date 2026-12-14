package io.github.andrianleah.lanternfish.iconpack.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The pack's latest GitHub release, without a token (60 requests an hour per address, and the pack asks once per
 * opening). GitHub leaves drafts and pre-releases out of `releases/latest`; a 404 means nothing is published yet.
 */
class GitHubReleases(private val userAgent: String, private val url: String = LATEST_URL) : ReleaseSource {
    override suspend fun latest(): Release? = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("User-Agent", userAgent)
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            parseLatest(code, body)
        } finally {
            connection.disconnect()
        }
    }

    /** GitHub's answer as a release: null for no release, or one with no APK or no plain version tag. */
    internal fun parseLatest(code: Int, body: String): Release? {
        if (code == 404) return null
        if (code !in 200..299) throw IOException("GitHub answered $code")
        val json = JSONObject(body)
        val version = Version.parse(json.optString("tag_name")) ?: return null
        val assets = json.optJSONArray("assets") ?: return null
        val apk = (0 until assets.length()).map { assets.getJSONObject(it) }.firstOrNull { it.optString("name").endsWith(".apk") } ?: return null
        val notes = if (json.isNull("body")) null else json.optString("body")
        return Release(version, releaseNotes(notes), apk.getString("browser_download_url"), apk.getLong("size"))
    }

    companion object {
        const val LATEST_URL = "https://api.github.com/repos/AndrianLeah/lanternfish-icon-pack/releases/latest"
        private const val TIMEOUT_MS = 15_000
    }
}
