package com.wakit.app.split

import android.media.MediaMetadataRetriever
import androidx.core.net.toUri
import androidx.media3.transformer.ExportException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowMediaMetadataRetriever
import org.robolectric.shadows.util.DataSource
import java.io.ByteArrayInputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
class VideoFilesTest {
    @get:Rule val temporary = TemporaryFolder()

    private val app = RuntimeEnvironment.getApplication()
    private val shared = "content://other.app/video".toUri()
    private val copies by lazy { File(temporary.root, "shared") }

    private fun describe(
        length: String?,
        width: String? = "1920",
    ) {
        val source = DataSource.toDataSource(app, shared)
        ShadowMediaMetadataRetriever.addMetadata(source, MediaMetadataRetriever.METADATA_KEY_DURATION, length)
        ShadowMediaMetadataRetriever.addMetadata(source, MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH, width)
        ShadowMediaMetadataRetriever.addMetadata(source, MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT, "1080")
    }

    private fun problem(link: String) =
        try {
            runBlocking { VideoFiles(app, copies).open(link.toUri()) }
            null
        } catch (e: SplitException) {
            e.problem
        }

    @Test
    fun `a video of 3 minutes is opened`() {
        describe("205000")
        shadowOf(app.contentResolver).registerInputStream(shared, ByteArrayInputStream(ByteArray(300_000)))
        val video = runBlocking { VideoFiles(app, copies).open(shared) }
        assertEquals(205_000L, video.durationMs)
        assertEquals(VideoSize(1920, 1080), video.size)
    }

    @Test
    fun `a sound or a broken file is not a video`() {
        describe("205000", width = null)
        assertEquals(Problem.NOT_A_VIDEO, problem("$shared"))
        describe(null)
        assertEquals(Problem.NOT_A_VIDEO, problem("$shared"))
    }

    @Test
    fun `another app cannot open our own files`() {
        val own = "${app.packageName}.files"
        assertFalse(isFromOutside("content://$own/parts/job.json".toUri(), own))
        assertFalse(isFromOutside("content://0@$own/parts/job.json".toUri(), own))
        assertFalse(isFromOutside("file:///data/data/com.wakit.app/files/parts/job.json".toUri(), own))
        assertTrue(isFromOutside(shared, own))
        assertEquals(Problem.NOT_A_VIDEO, problem("file:///sdcard/video.mp4"))
    }

    @Test
    fun `each error of the video library has its own message`() {
        assertEquals(Problem.VIDEO_GONE, problemOf(ExportException.ERROR_CODE_IO_FILE_NOT_FOUND))
        assertEquals(Problem.TOO_SHARP, problemOf(ExportException.ERROR_CODE_ENCODER_INIT_FAILED))
        assertEquals(Problem.CANNOT_DECODE, problemOf(ExportException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED))
        assertEquals(Problem.FAILED, problemOf(ExportException.ERROR_CODE_MUXING_FAILED))
    }
}
