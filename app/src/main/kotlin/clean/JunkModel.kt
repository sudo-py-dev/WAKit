package com.wakit.app.clean

import android.content.ContentResolver
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.util.Size
import androidx.core.net.toUri
import com.wakit.app.ui.readPhoto
import org.tensorflow.lite.Interpreter
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/** Taught for WAKit. It gives three shares that add up to 1: card, screenshot, and a photo to keep. */
private const val MODEL = "junk.tflite"
private val ANSWERS = listOf(Junk.CARDS, Junk.SCREENSHOTS, null)

/** So sure that about 1 of 100 ordinary photos is called junk. Lower finds more, and is wrong more often. */
internal const val SURE = 0.7f

/** The model sees each photo in this size. */
internal const val LOOK_PX = 224
private const val BYTES = 4
private const val THREADS = 2

/** The photo is measured in 8 x 8 parts. Soft skin and snow are near 9, so only less than this is really blurry. */
private const val PARTS = 8
private const val BLURRY = 8f

/** A picture of a video with less than this in it is black, or another single color. */
private const val EMPTY = 4.0

/** Small, because the model wants it so and because a small one is read quickly. Null when it cannot be opened. */
fun ContentResolver.photoToLookAt(file: WhatsAppFile): Bitmap? =
    try {
        readPhoto(ImageDecoder.createSource(this, file.link.toUri()), toDraw = true) { Size(LOOK_PX, LOOK_PX) }
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null // no access any more
    }

/** Works on the phone. No photo goes anywhere. */
class JunkModel(
    assets: AssetManager,
) : Eye {
    private val model = Interpreter(assets.numbers(MODEL), Interpreter.Options().setNumThreads(THREADS))
    private val question = room(LOOK_PX * LOOK_PX * 3)
    private val answer = room(ANSWERS.size)

    /** One question at a time: the buffers belong to this one model, and two at once fill them twice. */
    @Synchronized
    override fun look(photo: Bitmap): Junk? {
        val dots = photo.dots()
        return junkOf(ask(dots), SURE) ?: Junk.BLURRY.takeIf { sharpness(dots) < BLURRY }
    }

    @Synchronized
    override fun shares(picture: Bitmap): List<Float>? = picture.dots().takeIf { spread(it) > EMPTY }?.let(::ask)

    private fun ask(dots: IntArray): List<Float> {
        question.clear()
        dots.forEach { dot ->
            question.putFloat(Color.red(dot).toFloat())
            question.putFloat(Color.green(dot).toFloat())
            question.putFloat(Color.blue(dot).toFloat())
        }
        question.rewind()
        answer.clear()
        model.run(question, answer)
        answer.rewind()
        return ANSWERS.map { answer.getFloat() }
    }

    override fun close() = model.close()
}

/** What the three shares say. Null is a photo to keep. */
internal fun junkOf(
    shares: List<Float>,
    sure: Float,
): Junk? {
    val junk = shares.dropLast(1)
    return if (1 - shares.last() > sure) ANSWERS[junk.indexOf(junk.max())] else null
}

/** How far the dots are from their middle. Near 0 is one color all over, such as black before a video starts. */
internal fun spread(dots: IntArray): Double {
    val gray = gray(dots)
    val middle = gray.average()
    return sqrt(gray.sumOf { (it - middle) * (it - middle) } / gray.size)
}

private fun gray(dots: IntArray) =
    IntArray(dots.size) { (Color.red(dots[it]) * 3 + Color.green(dots[it]) * 6 + Color.blue(dots[it])) / 10 }

/** How much each dot differs from those around it, in the sharpest part of the photo. */
internal fun sharpness(dots: IntArray): Float {
    val gray = gray(dots)
    val side = (LOOK_PX - 2) / PARTS
    val parts = IntArray(PARTS * PARTS)
    for (y in 0 until side * PARTS) {
        for (x in 0 until side * PARTS) {
            val i = (y + 1) * LOOK_PX + x + 1
            val around = gray[i - 1] + gray[i + 1] + gray[i - LOOK_PX] + gray[i + LOOK_PX]
            parts[y / side * PARTS + x / side] += abs(4 * gray[i] - around)
        }
    }
    return parts.max() / (side * side).toFloat()
}

internal fun Bitmap.dots() = IntArray(LOOK_PX * LOOK_PX).also { getPixels(it, 0, LOOK_PX, 0, 0, LOOK_PX, LOOK_PX) }

private fun room(count: Int): ByteBuffer = ByteBuffer.allocateDirect(count * BYTES).order(ByteOrder.nativeOrder())

internal fun AssetManager.numbers(name: String): ByteBuffer {
    val bytes = open(name).use { it.readBytes() }
    return ByteBuffer
        .allocateDirect(bytes.size)
        .order(ByteOrder.LITTLE_ENDIAN)
        .put(bytes)
        .also { it.rewind() }
}
