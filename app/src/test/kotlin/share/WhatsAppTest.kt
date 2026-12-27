package com.wakit.app.share

import android.content.Intent
import android.content.pm.PackageInfo
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class WhatsAppTest {
    private val videos = (1..4).map { "content://com.wakit.app.files/parts/$it.mp4".toUri() }

    @Test
    fun `all parts go to WhatsApp in order, and it may read each one`() {
        val intent = sendMedia(videos, "video/mp4", WhatsApp.BUSINESS)
        assertEquals(Intent.ACTION_SEND_MULTIPLE, intent.action)
        assertEquals("com.whatsapp.w4b", intent.`package`)
        assertEquals(videos, IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        val readable = requireNotNull(intent.clipData)
        assertEquals(videos, (0 until readable.itemCount).map { readable.getItemAt(it).uri })
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    @Test
    fun `one part is sent as one video`() {
        val intent = sendMedia(videos.take(1), "video/mp4", WhatsApp.REGULAR)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals(videos[0], IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
    }

    @Test
    fun `only the installed apps are offered`() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals(emptyList<WhatsApp>(), installedWhatsApps(context))
        shadowOf(context.packageManager).installPackage(PackageInfo().apply { packageName = "com.whatsapp" })
        assertEquals(listOf(WhatsApp.REGULAR), installedWhatsApps(context))
    }

    @Test
    fun `the message is not sent, and its signs arrive as they are`() {
        val intent = openChat("972502345678", "1 & 2 = שלום?", WhatsApp.BUSINESS)
        assertEquals("972502345678", intent.data?.getQueryParameter("phone"))
        assertEquals("1 & 2 = שלום?", intent.data?.getQueryParameter("text"))
        assertEquals(WhatsApp.BUSINESS.appId, intent.`package`)
    }
}
