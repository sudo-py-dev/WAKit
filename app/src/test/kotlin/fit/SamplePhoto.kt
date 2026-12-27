package com.wakit.app.fit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

/** Sky above, a hill below, and a sun: so a turned, cut or wrong color photo is seen at once. */
fun samplePhoto(
    width: Int,
    height: Int,
): Bitmap {
    val photo = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(photo)
    canvas.drawColor(Color.rgb(90, 160, 230))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = Color.rgb(60, 140, 80)
    canvas.drawRect(0f, height * 0.6f, width.toFloat(), height.toFloat(), paint)
    paint.color = Color.rgb(255, 205, 90)
    canvas.drawCircle(width * 0.75f, height * 0.25f, minOf(width, height) * 0.12f, paint)
    return photo
}
