package com.wakit.app.sticker

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.Size
import androidx.core.graphics.withRotation
import androidx.core.graphics.withScale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** WhatsApp takes stickers of exactly this size, and wants a little empty space around. */
const val STICKER_PX = 512
private const val MARGIN = 16f
private const val ROUND = 36f

const val MOST_ZOOM = 5f

internal const val QUARTER = 90f
internal const val HALF_TURN = 180f

/** So near to a quarter, the slider stops exactly on it. In degrees. */
private const val NEAR = 4f

internal fun snapped(turn: Float): Float {
    val quarter = (turn / QUARTER).roundToInt() * QUARTER
    return if (abs(turn - quarter) <= NEAR) quarter else turn
}

enum class Shape { WHOLE, SQUARE, CIRCLE }

/** What of a photo is on the sticker. The middle is a part of the photo's width and height, from 0 to 1. */
data class Look(
    val shape: Shape = Shape.WHOLE,
    val zoom: Float = 1f,
    val middleX: Float = 0.5f,
    val middleY: Float = 0.5f,
    /** The photo has no background. */
    val isCutOut: Boolean = false,
    /** To the right, in degrees, from -180 to 180. */
    val turn: Float = 0f,
) {
    fun turnedBy(degrees: Float): Look {
        val next = (turn + degrees) % (2 * HALF_TURN)
        return copy(turn = if (next > HALF_TURN) next - 2 * HALF_TURN else next)
    }

    /** With a background or without it. What stands out has another size than the photo, so it starts in the middle. */
    fun withCutOut(isOn: Boolean) = Look(shape, isCutOut = isOn, turn = turn)

    /** How much smaller a turned sticker is, so that no corner is cut. A circle always fits. */
    fun fit(
        width: Float,
        height: Float,
    ): Float {
        if (shape == Shape.CIRCLE) return 1f
        val side = abs(sin(angle))
        val straight = abs(cos(angle))
        return maxOf(width, height) / maxOf(width * straight + height * side, width * side + height * straight)
    }

    private val angle get() = Math.toRadians(turn.toDouble()).toFloat()

    /** The part of the photo that is seen. It never leaves the photo. */
    fun windowOn(photo: Size): RectF {
        val wide = photo.width.toFloat()
        val high = photo.height.toFloat()
        if (shape == Shape.WHOLE) return RectF(0f, 0f, wide, high)
        val half = minOf(wide, high) / zoom.coerceIn(1f, MOST_ZOOM) / 2
        val x = (middleX * wide).coerceIn(half, wide - half)
        val y = (middleY * high).coerceIn(half, high - half)
        return RectF(x - half, y - half, x + half, y + half)
    }

    /** [right] and [down]: how far the finger moved, as a part of the sticker. The photo goes with the finger. */
    fun moved(
        right: Float,
        down: Float,
        zoomBy: Float,
        photo: Size,
    ): Look {
        val next = copy(zoom = (zoom * zoomBy).coerceIn(1f, MOST_ZOOM))
        val window = next.windowOn(photo)
        // The finger moves on the screen, and the photo lies turned under it
        val fit = fit(1f, 1f)
        val x = (right * cos(angle) + down * sin(angle)) / fit
        val y = (down * cos(angle) - right * sin(angle)) / fit
        val moved =
            next.copy(
                middleX = (window.centerX() - x * window.width()) / photo.width,
                middleY = (window.centerY() - y * window.height()) / photo.height,
            )
        // From the edge it comes back at once
        val end = moved.windowOn(photo)
        return moved.copy(middleX = end.centerX() / photo.width, middleY = end.centerY() / photo.height)
    }
}

/** Draws the sticker, [size] wide and high. The screen and the file use the same lines, so they look the same. */
fun Canvas.drawSticker(
    photo: Bitmap,
    look: Look,
    size: Float = STICKER_PX.toFloat(),
) {
    val from = look.windowOn(Size(photo.width, photo.height))
    val inside = STICKER_PX - 2 * MARGIN
    val scale = inside / maxOf(from.width(), from.height())
    val left = (STICKER_PX - from.width() * scale) / 2
    val top = (STICKER_PX - from.height() * scale) / 2
    val to = RectF(left, top, STICKER_PX - left, STICKER_PX - top)
    val round =
        when {
            look.shape == Shape.CIRCLE -> inside / 2
            look.shape == Shape.WHOLE && look.isCutOut -> 0f // or a hand in the corner is cut
            else -> ROUND
        }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    paint.shader =
        BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setRectToRect(from, to, Matrix.ScaleToFit.FILL) })
        }
    val fit = look.fit(to.width(), to.height())
    val middle = STICKER_PX / 2f
    withScale(size / STICKER_PX, size / STICKER_PX) {
        withRotation(look.turn, middle, middle) {
            withScale(fit, fit, middle, middle) { drawRoundRect(to, round, round, paint) }
        }
    }
}
