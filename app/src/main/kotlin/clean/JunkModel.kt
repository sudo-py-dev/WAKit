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
import kotlin.math.exp

/** Google's small model says what a photo is like, in 1024 numbers. */
private const val MODEL = "mobilenet_v3_small.tflite"
private const val LIKE = 1024

/** Three sums over those numbers, taught with sorted photos: card, screenshot, and a photo to keep. */
private const val SUMS = "junk.bin"
private val ANSWERS = listOf(Junk.CARDS, Junk.SCREENSHOTS, null)

/** So sure that about 1 of 100 ordinary photos is called junk. Lower finds more, and is wrong more often. */
internal const val SURE = 0.8f

/** The model sees each photo in this size. */
internal const val LOOK_PX = 224
private const val BYTES = 4
private const val THREADS = 2
private const val BRIGHTEST = 255f

/** The photo is measured in 8 x 8 parts. Soft skin and snow are near 9, so only less than this is really blurry. */
private const val PARTS = 8
private const val BLURRY = 8f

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
    private val sums = Sums(assets.numbers(SUMS))
    private val question = room(LOOK_PX * LOOK_PX * 3)
    private val answer = room(LIKE)

    override fun look(photo: Bitmap): Junk? {
        val dots = photo.dots()
        question.clear()
        dots.forEach { dot ->
            question.putFloat(Color.red(dot) / BRIGHTEST)
            question.putFloat(Color.green(dot) / BRIGHTEST)
            question.putFloat(Color.blue(dot) / BRIGHTEST)
        }
        question.rewind()
        answer.clear()
        model.run(question, answer)
        answer.rewind()
        val like = FloatArray(LIKE).also { answer.asFloatBuffer().get(it) }
        return sums.junkOf(like) ?: Junk.BLURRY.takeIf { sharpness(dots) < BLURRY }
    }

    override fun close() = model.close()
}

/** For each answer the weight of each number, and then one number to add for each answer. */
internal class Sums(
    numbers: ByteBuffer,
) {
    private val weights = FloatArray(ANSWERS.size * (LIKE + 1)).also { numbers.asFloatBuffer().get(it) }

    fun junkOf(like: FloatArray): Junk? {
        val sums =
            ANSWERS.indices.map { answer ->
                like.indices.fold(weights[ANSWERS.size * LIKE + answer]) { sum, i ->
                    sum + like[i] * weights[answer * LIKE + i]
                }
            }
        val shares = sums.map { exp(it - sums.max()) }
        val isJunk = 1 - shares.last() / shares.sum() > SURE
        return if (isJunk) ANSWERS[sums.dropLast(1).run { indexOf(max()) }] else null
    }
}

/** How much each dot differs from those around it, in the sharpest part of the photo. */
internal fun sharpness(dots: IntArray): Float {
    val gray = IntArray(dots.size) { (Color.red(dots[it]) * 3 + Color.green(dots[it]) * 6 + Color.blue(dots[it])) / 10 }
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
