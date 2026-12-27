package com.wakit.app

import android.content.Intent
import android.content.pm.PackageInfo
import android.net.Uri
import android.os.Looper
import androidx.core.content.IntentCompat
import androidx.test.core.app.ActivityScenario
import com.wakit.app.share.WhatsApp
import com.wakit.app.split.JobStore
import com.wakit.app.split.Next
import com.wakit.app.split.sampleJob
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 34, 36])
class MainActivityTest {
    private val app = RuntimeEnvironment.getApplication() as WakitApp

    /** The files are read on another thread, so this looks again until it is done. */
    private fun waitUntil(isDone: () -> Boolean) {
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idle()
            if (isDone()) return
            Thread.sleep(10)
        }
        throw AssertionError("It took too long")
    }

    @Test
    fun `ready parts open WhatsApp once, all of them in order`() {
        shadowOf(app.packageManager).installPackage(PackageInfo().apply { packageName = WhatsApp.REGULAR.appId })
        waitUntil { app.restored.isCompleted }
        val job =
            sampleJob().copy(createdAt = System.currentTimeMillis(), next = Next.SEND, target = WhatsApp.REGULAR)
        app.splitter
            .file(job, 1)
            .parentFile
            ?.mkdirs()
        job.parts.forEach { app.splitter.file(job, it.number).writeText("video") }
        JobStore(app.filesDir.resolve("parts")).save(job)
        app.splitter.restore()
        waitUntil { app.splitter.state.value.isReady }

        val open = Intent(app, MainActivity::class.java).setAction(MainActivity.SHOW_SPLIT)
        ActivityScenario.launch<MainActivity>(open).use {
            waitUntil {
                app.splitter.state.value.job
                    ?.sent == 4
            }
            val sent = shadowOf(app).nextStartedActivity
            assertEquals(WhatsApp.REGULAR.appId, sent.`package`)
            val files = IntentCompat.getParcelableArrayListExtra(sent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            assertEquals((1..4).map { "part-00$it.mp4" }, files.map { it.lastPathSegment })
            it.recreate()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("not again after rotation", null, shadowOf(app).nextStartedActivity)
        }
    }
}
