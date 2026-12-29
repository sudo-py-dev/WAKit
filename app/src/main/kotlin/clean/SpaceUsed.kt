package com.wakit.app.clean

import android.text.format.Formatter
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.wakit.app.R
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** A kind smaller than this would not be seen in the bar. */
private const val SMALLEST_PART = 0.02f

/** Null is a file of a kind that WAKit does not know. It is shown as a document. */
internal val Kind?.tone get() =
    when (this) {
        Kind.VIDEOS -> Tone.BLUE
        Kind.PHOTOS -> Tone.VIOLET
        Kind.VOICE -> Tone.AMBER
        Kind.STICKERS -> Tone.ROSE
        Kind.DOCUMENTS, null -> Tone.TEAL
    }

@get:DrawableRes
internal val Kind?.icon get() =
    when (this) {
        Kind.VIDEOS -> R.drawable.ic_movie
        Kind.PHOTOS -> R.drawable.ic_image
        Kind.VOICE -> R.drawable.ic_mic
        Kind.STICKERS -> R.drawable.ic_sticky_note_2
        Kind.DOCUMENTS, null -> R.drawable.ic_description
    }

/** How much space is used, and by what. The rows below have the same colors and say the numbers. */
@Composable
internal fun SpaceUsed(
    files: List<WhatsAppFile>,
    isCounting: Boolean,
) = Column(
    Modifier.fillMaxWidth().padding(bottom = Space.s).semantics(mergeDescendants = true) {},
    Arrangement.spacedBy(Space.xs),
) {
    val total = remember(files) { files.sumOf { it.size } }
    Text(size(total), style = MaterialTheme.typography.displayMedium)
    Text(stringResource(R.string.used_by_whatsapp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Box(Modifier.padding(vertical = Space.s)) { SpaceBar(files, Size.bigBar) }
    if (isCounting) LinearProgressIndicator(Modifier.fillMaxWidth())
    val text = if (isCounting) R.string.counting else R.string.nothing_chosen
    Text(stringResource(text), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** One piece for each kind of file, as long as the space it takes. */
@Composable
internal fun SpaceBar(
    files: List<WhatsAppFile>,
    high: Dp,
) {
    val sizes =
        remember(files) {
            val each = files.groupingBy { it.kind }.fold(0L) { sum, file -> sum + file.size }
            Kind.entries.associateWith { each[it] ?: 0 }.filterValues { it > 0 }
        }
    val total = sizes.values.sum()
    Row(Modifier.fillMaxWidth().height(high), Arrangement.spacedBy(Space.hair)) {
        sizes.forEach { (kind, bytes) ->
            val part = (bytes.toFloat() / total).coerceAtLeast(SMALLEST_PART)
            Box(Modifier.weight(part).fillMaxHeight().background(kind.tone.strong, RoundedCornerShape(Corner.small)))
        }
        if (sizes.isEmpty()) {
            val empty = MaterialTheme.colorScheme.surfaceVariant
            Box(Modifier.fillMaxSize().background(empty, RoundedCornerShape(Corner.small)))
        }
    }
}

/** The number and its unit stay on one line. */
@Composable
internal fun size(bytes: Long): String =
    Formatter.formatShortFileSize(LocalContext.current, bytes).replace(' ', '\u00A0')
