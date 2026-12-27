package com.wakit.app.sticker

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val MODEL = "u2netp.tflite"

/** The model sees each photo in this size. */
internal const val MODEL_PX = 320
private const val BYTES = 4
private const val THREADS = 4

/** How sure the model is: below [LEAST] is background, and above [SURE] is not. Between them is a soft edge. */
private const val LEAST = 0.2f
private const val SURE = 0.8f
private const val SEEN = 0.5f

/** Less than this part of the photo is nothing. */
private const val SMALLEST = 0.003f

/** What the model was taught with: the middle and the spread of red, green and blue. */
private val MIDDLE = floatArrayOf(0.485f, 0.456f, 0.406f)
private val SPREAD = floatArrayOf(0.229f, 0.224f, 0.225f)

/** Takes the background away. */
fun interface CutOut {
    /** Only the person or thing, with nothing around it. Null when nothing stands out in the photo. */
    fun cut(photo: Bitmap): Bitmap?
}

/** Works on the phone, with the small U-2-Net model. No photo goes anywhere. */
class ModelCutOut(
    private val assets: AssetManager,
) : CutOut {
    override fun cut(photo: Bitmap): Bitmap? {
        val model = assets.open(MODEL).use { it.readBytes() }
        val answer = numbers(MODEL_PX * MODEL_PX)
        Interpreter(
            ByteBuffer.allocateDirect(model.size).order(ByteOrder.nativeOrder()).put(model),
            Interpreter.Options().setNumThreads(THREADS),
        ).use { it.run(questionFor(photo), answer) }
        answer.rewind()
        return photo.keepOnly(FloatArray(MODEL_PX * MODEL_PX).also { answer.asFloatBuffer().get(it) })
    }
}

private fun numbers(count: Int): ByteBuffer = ByteBuffer.allocateDirect(count * BYTES).order(ByteOrder.nativeOrder())

/** Red, green and blue of each dot, one after the other, as the model learned them. */
internal fun questionFor(photo: Bitmap): ByteBuffer {
    val dots = IntArray(MODEL_PX * MODEL_PX)
    photo.scale(MODEL_PX, MODEL_PX).getPixels(dots, 0, MODEL_PX, 0, 0, MODEL_PX, MODEL_PX)
    val brightest = dots.maxOf { maxOf(Color.red(it), Color.green(it), Color.blue(it)) }.coerceAtLeast(1)
    val question = numbers(dots.size * MIDDLE.size)
    dots.forEach { dot ->
        question.putFloat((Color.red(dot) / brightest.toFloat() - MIDDLE[0]) / SPREAD[0])
        question.putFloat((Color.green(dot) / brightest.toFloat() - MIDDLE[1]) / SPREAD[1])
        question.putFloat((Color.blue(dot) / brightest.toFloat() - MIDDLE[2]) / SPREAD[2])
    }
    question.rewind()
    return question
}

/** [sure] says for each of [MODEL_PX] x [MODEL_PX] places how sure the model is, from 0 to 1. */
internal fun Bitmap.keepOnly(sure: FloatArray): Bitmap? {
    if (sure.count { it > SEEN } < sure.size * SMALLEST) return null
    // Android does not stop at 0 and 1 by itself
    val solid = IntArray(sure.size) { Color.argb(((sure[it] - LEAST) / (SURE - LEAST)).coerceIn(0f, 1f), 0f, 0f, 0f) }
    val seen = solid.indices.filter { Color.alpha(solid[it]) > 0 }
    // One dot more on each side, for the soft edge
    val place =
        Rect(
            (seen.minOf { it % MODEL_PX } - 1).coerceAtLeast(0) * width / MODEL_PX,
            (seen.first() / MODEL_PX - 1).coerceAtLeast(0) * height / MODEL_PX,
            (seen.maxOf { it % MODEL_PX } + 2).coerceAtMost(MODEL_PX) * width / MODEL_PX,
            (seen.last() / MODEL_PX + 2).coerceAtMost(MODEL_PX) * height / MODEL_PX,
        )
    val result = createBitmap(place.width().coerceAtLeast(1), place.height().coerceAtLeast(1))
    val mask = Bitmap.createBitmap(solid, MODEL_PX, MODEL_PX, Bitmap.Config.ARGB_8888)
    val whole = Rect(-place.left, -place.top, width - place.left, height - place.top)
    val keep = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    Canvas(result).apply {
        drawBitmap(this@keepOnly, null, whole, null)
        drawBitmap(mask, null, whole, keep)
    }
    return result
}
