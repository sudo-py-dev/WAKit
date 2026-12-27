package com.wakit.app.split

import androidx.annotation.StringRes
import com.wakit.app.R

enum class Quality(
    /** The short side of the picture, or null for the size of the original. */
    val shortSide: Int?,
    @param:StringRes val label: Int,
) {
    P720(720, R.string.quality_720),
    P1080(1080, R.string.quality_1080),
    ORIGINAL(null, R.string.quality_original),
}

data class VideoSize(
    val width: Int,
    val height: Int,
) {
    val shortSide get() = minOf(width, height)
    val pixels get() = width.toLong() * height
}

/** The size of the parts. A small video is never made bigger. */
fun Quality.sizeOf(video: VideoSize): VideoSize {
    val target = shortSide ?: return video
    if (video.shortSide <= target) return video
    val scale = target.toDouble() / video.shortSide
    return VideoSize((video.width * scale).toInt() / 2 * 2, (video.height * scale).toInt() / 2 * 2)
}

private const val BITS_PER_PIXEL = 5
private const val SOUND_BITS = 192_000L

fun VideoSize.bitrate(): Int = (pixels * BITS_PER_PIXEL).coerceIn(1_000_000L, 60_000_000L).toInt()

/** How much space the parts need, with a tenth to spare. */
fun bytesFor(
    lengthMs: Long,
    size: VideoSize,
): Long = (size.bitrate() + SOUND_BITS) * lengthMs / 8_000 * 11 / 10
