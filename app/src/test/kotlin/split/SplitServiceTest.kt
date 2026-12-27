package com.wakit.app.split

import android.Manifest
import android.content.pm.PackageManager
import com.wakit.app.WakitApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowPowerManager

@RunWith(RobolectricTestRunner::class)
class SplitServiceTest {
    private val app = RuntimeEnvironment.getApplication() as WakitApp

    @Test
    fun `the phone stays awake while it works, and not a moment longer`() {
        app.splitter.open(Video("content://gallery/1", 205_000, VideoSize(1920, 1080)), 60_000, Quality.P720)
        app.splitter.start(Next.SAVE)
        val service = Robolectric.buildService(SplitService::class.java).create().startCommand(0, 1)
        val awake = requireNotNull(ShadowPowerManager.getLatestWakeLock())
        assertTrue(awake.isHeld)
        service.destroy()
        assertFalse(awake.isHeld)
    }

    @Test
    fun `the app cannot use the internet`() {
        val asked =
            app.packageManager
                .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()
                .toList()
        val network = listOf(Manifest.permission.INTERNET, Manifest.permission.ACCESS_NETWORK_STATE)
        assertEquals(emptyList<String>(), asked.filter { it in network })
    }
}
