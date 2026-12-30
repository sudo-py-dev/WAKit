package com.wakit.app.work

import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.ProgressStyle

private const val ALL = 100

/** More pieces than this are too small to see. */
private const val MOST_PIECES = 12

/**
 * Work that goes on. From Android 16 it may stand in the status bar and on the lock screen, with how far it is. The
 * bar is in [pieces], one for each part. [progress] is from 0 to 1, and null when nobody knows yet.
 */
fun NotificationCompat.Builder.asLiveWork(
    progress: Float?,
    pieces: Int = 1,
): NotificationCompat.Builder {
    setOngoing(true)
    setOnlyAlertOnce(true)
    setCategory(NotificationCompat.CATEGORY_PROGRESS)
    setRequestPromotedOngoing(true)
    val percent = ((progress ?: 0f) * ALL).toInt()
    if (progress != null) setShortCriticalText("$percent%")
    if (Build.VERSION.SDK_INT < 36) return setProgress(ALL, percent, progress == null)
    val style = ProgressStyle().setProgressIndeterminate(progress == null)
    val shown = pieces.takeIf { it in 1..MOST_PIECES } ?: 1
    repeat(shown) { style.addProgressSegment(ProgressStyle.Segment(ALL)) }
    return setStyle(style.setProgress(percent * shown))
}
