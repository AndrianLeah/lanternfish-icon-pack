package io.github.andrianleah.lanternfish.iconpack.update

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** Under Robolectric, so that `org.json` is the real one. */
@RunWith(AndroidJUnit4::class)
class GitHubReleasesTest {
    private val releases = GitHubReleases("test")

    @Test
    fun latestReleaseWithItsApk() {
        val json = """{"tag_name":"v1.1.0","body":"- New icons","assets":[{"name":"lanternfish-icon-pack.apk","size":1500000,"browser_download_url":"https://x/a.apk"}]}"""
        assertEquals(Release(Version(1, 1, 0), listOf("New icons"), "https://x/a.apk", 1_500_000), releases.parseLatest(200, json))
    }

    @Test
    fun noReleaseYetIsNull() = assertNull(releases.parseLatest(404, ""))

    @Test
    fun releaseWithoutApkOrPlainTagIsNotOffered() {
        assertNull(releases.parseLatest(200, """{"tag_name":"v1.1.0","assets":[]}"""))
        assertNull(releases.parseLatest(200, """{"tag_name":"v1.1.0-beta","assets":[{"name":"a.apk","size":1,"browser_download_url":"u"}]}"""))
    }

    @Test(expected = IOException::class)
    fun otherAnswersThrow() {
        releases.parseLatest(403, "{}")
    }
}
