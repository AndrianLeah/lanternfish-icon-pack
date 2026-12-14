package io.github.andrianleah.lanternfish.iconpack.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.installApp
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The apps the TV can launch, read from Robolectric's package manager. */
@RunWith(AndroidJUnit4::class)
class InstalledAppsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val pm = context.packageManager

    private fun queried(prefix: String) = InstalledApps.query(pm).filter { it.packageName.startsWith(prefix) }

    @Test
    fun phoneOnlyAppListedOnceWithItsActivity() {
        pm.installApp("com.example.tv", "TV app", activities = arrayOf("com.example.tv.TvActivity" to Intent.CATEGORY_LEANBACK_LAUNCHER))
        pm.installApp("com.example.phone", "Phone app", activities = arrayOf("com.example.phone.MainActivity" to Intent.CATEGORY_LAUNCHER))
        // The phone activity comes first, but the TV's own entry wins.
        pm.installApp(
            "com.example.both",
            "Both",
            activities = arrayOf(
                "com.example.both.PhoneActivity" to Intent.CATEGORY_LAUNCHER,
                "com.example.both.TvActivity" to Intent.CATEGORY_LEANBACK_LAUNCHER,
            ),
        )

        val apps = queried("com.example.")
        assertEquals(3, apps.size)
        assertEquals(
            setOf(
                LaunchableApp("com.example.tv", "TV app", "com.example.tv.TvActivity", isSystem = false, isUpdatedSystem = false),
                LaunchableApp("com.example.phone", "Phone app", "com.example.phone.MainActivity", isSystem = false, isUpdatedSystem = false),
                LaunchableApp("com.example.both", "Both", "com.example.both.TvActivity", isSystem = false, isUpdatedSystem = false),
            ),
            apps.toSet(),
        )
        // The pack's own MainActivity answers both categories, and is listed once too.
        assertEquals(1, queried(context.packageName).size)
    }

    @Test
    fun systemFlagsAreRead() {
        val leanback = Intent.CATEGORY_LEANBACK_LAUNCHER
        pm.installApp("com.example.builtin", "Built in", ApplicationInfo.FLAG_SYSTEM, "com.example.builtin.Main" to leanback)
        pm.installApp(
            "com.example.updated",
            "Updated",
            ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP,
            "com.example.updated.Main" to leanback,
        )

        val apps = queried("com.example.").associateBy { it.packageName }
        assertEquals(true to false, apps.getValue("com.example.builtin").let { it.isSystem to it.isUpdatedSystem })
        assertEquals(true to true, apps.getValue("com.example.updated").let { it.isSystem to it.isUpdatedSystem })
    }
}
