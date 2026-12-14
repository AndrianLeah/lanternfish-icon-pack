package io.github.andrianleah.lanternfish.iconpack.ui

import org.junit.Assert.assertEquals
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
}
