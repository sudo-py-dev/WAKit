package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private val Tile = RoundedCornerShape(Corner.control)

/** One square of a grid that can be pressed, held and chosen. */
@Composable
fun PictureTile(
    spoken: String,
    @DrawableRes icon: Int,
    isChosen: Boolean,
    onClick: () -> Unit,
    onHold: () -> Unit,
    holdName: String,
    key: Any,
    badge: String? = null,
    isVideo: Boolean = false,
    load: suspend () -> ImageBitmap?,
) = Box(
    Modifier
        .aspectRatio(1f)
        .clip(Tile)
        .combinedClickable(onLongClickLabel = holdName, onLongClick = onHold, onClick = onClick)
        .semantics {
            contentDescription = spoken
            selected = isChosen
        },
) {
    Picture(key, icon, Modifier.fillMaxSize(), load = load)
    if (isVideo) {
        PlayMark(Modifier.align(Alignment.Center).size(Size.playSmall))
    }
    if (badge != null) Badge(badge, Modifier.align(Alignment.BottomEnd))
    if (isChosen) {
        Box(Modifier.fillMaxSize().border(Space.xs, MaterialTheme.colorScheme.primary, Tile))
        CheckMark(Modifier.align(Alignment.TopEnd))
    }
}
