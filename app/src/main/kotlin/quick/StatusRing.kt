package com.wakit.app.quick

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import com.wakit.app.R
import com.wakit.app.ui.theme.OnPicture
import com.wakit.app.ui.theme.Stage

/** Big enough for the biggest widget, and small enough for Android, that sends it to the launcher. */
private const val SIDE = 360
private const val LINE = 0.055f
private const val INSIDE = 0.39f
private const val BADGE = 0.15f
private const val HOLE = 0.03f

/** More lines than this would run together. The number says how many there are. */
private const val MOST = 20
private const val ROUND = 360f
private const val TOP = -90f

/** The newest status in a ring, with one line for each that waits, as WhatsApp draws it. A widget has no canvas. */
internal fun statusRing(
    context: Context,
    news: News,
    withNumber: Boolean,
): Bitmap {
    val ring = createBitmap(SIDE, SIDE)
    val canvas = Canvas(ring)
    val middle = SIDE / 2f
    val waiting = news.waiting ?: 0
    canvas.lines(waiting)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Stage.glow.toArgb() }
    news.picture?.let { paint.shader = cover(it) }
    canvas.drawCircle(middle, middle, SIDE * INSIDE, paint)
    if (news.picture ==
        null
    ) {
        canvas.sign(context, if (waiting > 0) R.drawable.ic_movie else R.drawable.ic_photo_library)
    }
    if (withNumber && waiting > 0) canvas.number("$waiting")
    return ring
}

private fun Canvas.lines(waiting: Int) {
    val line = SIDE * LINE
    val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = line
            strokeCap = Paint.Cap.ROUND
            color = (if (waiting > 0) Stage.main else OnPicture.line).toArgb()
        }
    val place = RectF(line, line, SIDE - line, SIDE - line)
    val count = waiting.coerceIn(1, MOST)
    if (count == 1) return drawOval(place, paint)
    val step = ROUND / count
    // The round ends of a line need room too
    val gap = minOf(GAP, step / 2)
    repeat(count) { drawArc(place, TOP + it * step + gap / 2, step - gap, false, paint) }
}

private const val GAP = 13f

/** The middle of the picture fills the circle. */
private fun cover(picture: Bitmap): Shader {
    val readable =
        if (picture.config == Bitmap.Config.HARDWARE) picture.copy(Bitmap.Config.ARGB_8888, false) else picture
    val scale = SIDE * INSIDE * 2 / minOf(readable.width, readable.height)
    val place = Matrix()
    place.setScale(scale, scale)
    place.postTranslate((SIDE - readable.width * scale) / 2, (SIDE - readable.height * scale) / 2)
    return BitmapShader(readable, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(place) }
}

private fun Canvas.sign(
    context: Context,
    @DrawableRes icon: Int,
) = ContextCompat.getDrawable(context, icon)?.mutate()?.run {
    val edge = SIDE / 3
    setTint(Stage.text.toArgb())
    setBounds(edge, edge, SIDE - edge, SIDE - edge)
    draw(this@sign)
}

private fun Canvas.number(text: String) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val high = SIDE * BADGE
    paint.textSize = high * 1.25f
    paint.typeface = Typeface.DEFAULT_BOLD
    paint.textAlign = Paint.Align.CENTER
    val half = maxOf(high, paint.measureText(text) / 2 + high / 2)
    val place = RectF(SIDE - 2 * half, SIDE - 2 * high, SIDE.toFloat(), SIDE.toFloat())
    paint.color = Stage.back.toArgb()
    drawRoundRect(place, high, high, paint)
    place.inset(SIDE * HOLE, SIDE * HOLE)
    paint.color = Stage.main.toArgb()
    drawRoundRect(place, high, high, paint)
    paint.color = Stage.onMain.toArgb()
    drawText(text, place.centerX(), place.centerY() - (paint.ascent() + paint.descent()) / 2, paint)
}
