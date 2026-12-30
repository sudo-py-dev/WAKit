package com.wakit.app.split

import android.Manifest
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
import android.os.Build
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.wakit.app.BuildConfig
import com.wakit.app.WakitApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowPowerManager

@RunWith(RobolectricTestRunner::class)
class SplitServiceTest {
    private val app = RuntimeEnvironment.getApplication() as WakitApp

    private fun started(): ServiceController<SplitService> {
        app.splitter.open(Video("content://gallery/1", 205_000, VideoSize(1920, 1080)), 60_000, Quality.P720)
        app.splitter.start(Next.SAVE)
        return Robolectric.buildService(SplitService::class.java).create().startCommand(0, 1)
    }

    @Test
    @Config(sdk = [34, 35, 36])
    fun `Android is told what kind of work it is, or it closes the app`() {
        val media = Build.VERSION.SDK_INT >= 35
        val wanted = if (media) FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING else FOREGROUND_SERVICE_TYPE_DATA_SYNC
        assertEquals(wanted, started().get().foregroundServiceType)
    }

    /** On a phone it is a live update from the second version of Android 16. */
    @Test
    fun `it may stand in the status bar, with how far it is and Stop`() {
        val shown = shadowOf(started().get()).lastForegroundNotification
        assertTrue(NotificationCompat.hasPromotableCharacteristics(shown))
        assertEquals("0%", NotificationCompat.getShortCriticalText(shown))
        assertEquals("Stop", shown.actions.single().title)
    }

    @Test
    fun `Cancel and then Send does not stop the new work`() {
        val service = started()
        app.splitter.cancel()
        app.splitter.start(Next.SEND)
        app.splitter.cancel()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("only its own start is ended", 1, shadowOf(service.get()).stopSelfId)
    }

    @Test
    fun `the phone stays awake while it works, and not a moment longer`() {
        val service = started()
        val awake = requireNotNull(ShadowPowerManager.getLatestWakeLock())
        assertTrue(awake.isHeld)
        service.destroy()
        assertFalse(awake.isHeld)
    }

    @Test
    fun `the internet is only asked for updates`() {
        val asked =
            app.packageManager
                .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()
                .toList()
        val network = listOf(Manifest.permission.INTERNET, Manifest.permission.ACCESS_NETWORK_STATE)
        // The GitHub app looks for a new version. Google Play brings its own
        val allowed = if (BuildConfig.FLAVOR == "github") listOf(Manifest.permission.INTERNET) else emptyList()
        assertEquals(allowed, asked.filter { it in network })
    }
}
