package io.github.andrianleah.lanternfish.iconpack.ui

import io.github.andrianleah.lanternfish.iconpack.data.MAX_REQUEST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The checked To draw apps, as the request will read them. */
class CheckedAppsTest {
    @Test
    fun toggleChecksThenUnchecks() {
        val apps = CheckedApps()
        apps.toggle("org.xbmc.kodi")
        apps.toggle("com.plexapp.android")
        assertEquals(setOf("org.xbmc.kodi", "com.plexapp.android"), apps.checked)
        apps.toggle("org.xbmc.kodi")
        assertEquals(setOf("com.plexapp.android"), apps.checked)
    }

    @Test
    fun appsNoLongerListedAreForgotten() {
        val apps = CheckedApps(setOf("org.xbmc.kodi", "com.plexapp.android"))
        apps.keepOnly(setOf("com.plexapp.android", "tv.pluto.android"))
        assertEquals(setOf("com.plexapp.android"), apps.checked)
    }

    @Test
    fun anAppPastTheCapIsRefusedUntilOneIsUnchecked() {
        val ten = (1..MAX_REQUEST).map { "com.example.app$it" }
        val apps = CheckedApps(ten.toSet())
        assertFalse(apps.refused)

        apps.toggle("com.example.app11")
        assertEquals(ten.toSet(), apps.checked)
        assertTrue(apps.refused)

        apps.toggle("com.example.app1")
        assertFalse(apps.refused)
        apps.toggle("com.example.app11")
        assertEquals(ten.toSet() - "com.example.app1" + "com.example.app11", apps.checked)
    }
}
