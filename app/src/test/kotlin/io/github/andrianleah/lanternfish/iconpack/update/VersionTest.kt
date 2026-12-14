package io.github.andrianleah.lanternfish.iconpack.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTest {
    @Test
    fun parsesPlainTagsOnly() {
        assertEquals(Version(1, 0, 0), Version.parse("v1.0.0"))
        assertEquals(Version(1, 2, 3), Version.parse("1.2.3"))
        listOf("1.0", "v1.1.0-beta", "1.100.0", "1.0.100", "").forEach { assertNull(it, Version.parse(it)) }
    }

    @Test
    fun codeOrdersVersions() {
        assertEquals(10_000L, Version(1, 0, 0).code)
        assertTrue(Version(1, 0, 10) < Version(1, 1, 0))
        assertEquals("1.2.3", Version(1, 2, 3).toString())
    }

    @Test
    fun notesAreShortLinesAtMostSix() {
        assertEquals(listOf("New icons for Kodi", "Spotify redrawn"), releaseNotes("## 1.1\n\n- New icons for Kodi\n* Spotify redrawn\n"))
        assertEquals(6, releaseNotes((1..9).joinToString("\n") { "- line $it" }).size)
        assertEquals(emptyList<String>(), releaseNotes(null))
    }
}
