package com.wakit.app.share

import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SharedTest {
    private val good = "content://org.telegram.files/1.webp".toUri()

    private fun sent(vararg files: Uri) =
        Intent(Intent.ACTION_SEND_MULTIPLE)
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(*files))
            .sharedFiles("com.wakit.app")

    @Test
    fun `an app cannot make WAKit read its own files`() {
        val own =
            listOf(
                "file:///data/data/com.wakit.app/no_backup/messages.db",
                "content://com.wakit.app.files/parts/1/part-001.mp4",
                "content://0@com.wakit.app.files/parts/1/part-001.mp4",
                "content://com.wakit.app/x",
                "https://example.com/1.webp",
                "",
            ).map { it.toUri() }
        assertEquals(listOf(good), sent(*own.toTypedArray(), good))
    }

    @Test
    fun `one file, and nothing at all`() {
        val one = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, good)
        assertEquals(listOf(good), one.sharedFiles("com.wakit.app"))
        assertEquals(emptyList<Uri>(), Intent(Intent.ACTION_SEND).sharedFiles("com.wakit.app"))
        assertEquals("another app with a like name", 1, sent("content://com.wakit.apple/1".toUri()).size)
    }
}
