package com.wakit.app.clean

import java.util.Calendar

/** What people rarely miss. Stickers are known by their folder, and all others are a guess from the picture itself. */
enum class Junk { CARDS, SCREENSHOTS, BLURRY, STICKERS }

/** How old a file is at least, in months. */
val JUNK_MONTHS = listOf(1, 3, 6, 12)

/** Files from before this moment are old enough. */
fun monthsBefore(
    now: Long,
    months: Int,
): Long =
    Calendar
        .getInstance()
        .apply {
            timeInMillis = now
            add(Calendar.MONTH, -months)
        }.timeInMillis
