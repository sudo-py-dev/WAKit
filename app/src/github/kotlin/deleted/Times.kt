package com.wakit.app.deleted

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import java.time.LocalDate

/** The time today, and else the day. */
@Composable
internal fun shortWhen(at: Long): String =
    if (dayOf(at) == LocalDate.now()) timeOf(at) else day(at, DateUtils.FORMAT_ABBREV_ALL)

@Composable
internal fun dayName(at: Long): String =
    if (dayOf(at) == LocalDate.now()) stringResource(R.string.today) else day(at, DateUtils.FORMAT_SHOW_WEEKDAY)

@Composable
private fun day(
    at: Long,
    more: Int,
): String =
    if (dayOf(at) == LocalDate.now().minusDays(1)) {
        stringResource(R.string.yesterday)
    } else {
        DateUtils.formatDateTime(
            LocalContext.current,
            at,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_YEAR or more,
        )
    }

@Composable
internal fun timeOf(at: Long): String = DateUtils.formatDateTime(LocalContext.current, at, DateUtils.FORMAT_SHOW_TIME)

/** A name or a time in another direction would jump into the middle of the line. */
internal fun alone(text: String) = "\u2068$text\u2069"
