package io.github.andrianleah.lanternfish.iconpack

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.iconpack.update.Version
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** A build without `-Ppack.version` is 1.0.0, a version the updater can compare with GitHub's tags. */
@RunWith(AndroidJUnit4::class)
class InstalledVersionTest {
    @Test
    fun installedVersionIsAPlainRelease() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(Version(1, 0, 0), Version.parse(context.installedVersion()))
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        assertEquals(10_000L, info.longVersionCode)
    }
}
