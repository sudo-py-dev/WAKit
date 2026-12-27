package com.wakit.app.split

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Makes a part anew, picture by picture. A copy without that can only start at a key frame, seconds away from the cut.
 */
@OptIn(UnstableApi::class)
class Media3PartMaker(
    private val context: Context,
) : PartMaker {
    override suspend fun make(
        job: SplitJob,
        part: Part,
        out: File,
        onProgress: (Float) -> Unit,
    ) {
        val size = job.quality.sizeOf(job.video.size)
        val result =
            withContext(Dispatchers.Main) {
                // why: Media3 must be used from a thread with a looper. It works on its own threads
                val transformer = transformer(size)
                coroutineScope {
                    val watcher =
                        launch {
                            val holder = ProgressHolder()
                            while (isActive) {
                                delay(PROGRESS_MS)
                                if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                                    onProgress(holder.progress / 100f)
                                }
                            }
                        }
                    transformer.export(composition(job, part, size), out).also { watcher.cancel() }
                }
            }
        val smaller = minOf(result.width, result.height) < size.shortSide * 9 / 10
        if (smaller && job.quality != Quality.P720) throw SplitException(Problem.TOO_SHARP)
        val length = withContext(Dispatchers.IO) { lengthOf(out) }
        if (length < part.lengthMs - MISSING_MS) throw SplitException(Problem.FAILED)
    }

    private fun transformer(size: VideoSize) =
        Transformer
            .Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(
                DefaultEncoderFactory
                    .Builder(context)
                    // Asking for a bitrate also means that the video is never just copied
                    .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(size.bitrate()).build())
                    .build(),
            ).build()

    private fun composition(
        job: SplitJob,
        part: Part,
        size: VideoSize,
    ): Composition {
        val isLast = part.endMs >= job.video.durationMs
        val clip =
            MediaItem.ClippingConfiguration
                .Builder()
                .setStartPositionMs(part.startMs)
                .setEndPositionMs(if (isLast) C.TIME_END_OF_SOURCE else part.endMs)
                .build()
        val item =
            MediaItem
                .Builder()
                .setUri(job.video.uri)
                .setClippingConfiguration(clip)
                .build()
        val scale = if (size == job.video.size) emptyList() else listOf(Presentation.createForShortSide(size.shortSide))
        val edited = EditedMediaItem.Builder(item).setEffects(Effects(emptyList(), scale)).build()
        // WhatsApp shows HDR videos too pale. Android 9 has no HDR to change
        val colors =
            if (Build.VERSION.SDK_INT >= 29) {
                Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL
            } else {
                Composition.HDR_MODE_KEEP_HDR
            }
        return Composition
            .Builder(
                EditedMediaItemSequence.withAudioAndVideoFrom(listOf(edited)),
            ).setHdrMode(colors)
            .build()
    }

    private suspend fun Transformer.export(
        composition: Composition,
        out: File,
    ): ExportResult =
        suspendCancellableCoroutine { waiting ->
            addListener(
                object : Transformer.Listener {
                    override fun onCompleted(
                        composition: Composition,
                        exportResult: ExportResult,
                    ) = waiting.resume(exportResult)

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) = waiting.resumeWithException(
                        SplitException(problemOf(exportException.errorCode), exportException),
                    )
                },
            )
            waiting.invokeOnCancellation { cancel() }
            start(composition, out.path)
        }

    private fun lengthOf(file: File): Long =
        MediaMetadataRetriever().use {
            it.setDataSource(file.path)
            it.number(MediaMetadataRetriever.METADATA_KEY_DURATION) ?: 0
        }

    private companion object {
        const val PROGRESS_MS = 200L
        const val MISSING_MS = 1_000L
    }
}

@OptIn(UnstableApi::class)
internal fun problemOf(code: Int): Problem =
    when (code) {
        ExportException.ERROR_CODE_IO_UNSPECIFIED,
        ExportException.ERROR_CODE_IO_FILE_NOT_FOUND,
        ExportException.ERROR_CODE_IO_NO_PERMISSION,
        -> Problem.VIDEO_GONE

        ExportException.ERROR_CODE_DECODER_INIT_FAILED,
        ExportException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        -> Problem.CANNOT_DECODE

        ExportException.ERROR_CODE_ENCODER_INIT_FAILED,
        ExportException.ERROR_CODE_ENCODING_FORMAT_UNSUPPORTED,
        -> Problem.TOO_SHARP

        else -> Problem.FAILED
    }
