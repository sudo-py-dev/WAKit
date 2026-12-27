package com.wakit.app.clean

import android.text.format.Formatter
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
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
internal fun SpaceCard(
    files: List<WhatsAppFile>,
    isCounting: Boolean,
) {
    val sizes =
        remember(files) {
            Kind.entries.associateWith { kind ->
                files.filter { it.kind == kind }.sumOf { it.size }
            }
        }
    val total = sizes.values.sum()
    Surface(shape = RoundedCornerShape(Corner.card), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            Modifier.fillMaxWidth().padding(Space.l).semantics(mergeDescendants = true) {},
            Arrangement.spacedBy(Space.xs),
        ) {
            Text(size(total), style = MaterialTheme.typography.displaySmall)
            Text(stringResource(R.string.used_by_whatsapp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                Modifier
                    .padding(vertical = Space.s)
                    .fillMaxWidth()
                    .height(Size.bar)
                    .clip(RoundedCornerShape(Corner.small))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                Arrangement.spacedBy(Space.hair),
            ) {
                sizes.filterValues { it > 0 }.forEach { (kind, bytes) ->
                    val part = (bytes.toFloat() / total).coerceAtLeast(SMALLEST_PART)
                    Box(Modifier.weight(part).fillMaxHeight().background(kind.tone.strong))
                }
            }
            if (isCounting) LinearProgressIndicator(Modifier.fillMaxWidth())
            val text = if (isCounting) R.string.counting else R.string.nothing_chosen
            Text(stringResource(text), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The number and its unit stay on one line. */
@Composable
internal fun size(bytes: Long): String =
    Formatter.formatShortFileSize(LocalContext.current, bytes).replace(' ', '\u00A0')
