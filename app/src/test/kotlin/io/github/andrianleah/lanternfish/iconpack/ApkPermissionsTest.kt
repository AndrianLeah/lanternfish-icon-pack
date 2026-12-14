package io.github.andrianleah.lanternfish.iconpack

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The permissions of the app as built, libraries' manifests merged in: what `PackContentsTest` can't see in the
 * pack's own manifest.
 */
@RunWith(AndroidJUnit4::class)
class ApkPermissionsTest {
    @Test
    fun apkRequestsOnlyItsOwnReceiverPermission() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions.orEmpty().toSet()
        assertTrue("INTERNET requested", Manifest.permission.INTERNET !in requested)
        assertTrue("QUERY_ALL_PACKAGES requested", Manifest.permission.QUERY_ALL_PACKAGES !in requested)
        // androidx.core's own, which only guards the app's receivers against other apps.
        assertEquals(setOf("${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"), requested)
    }
}
