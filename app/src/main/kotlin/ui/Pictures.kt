package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.wakit.app.R
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

/** A picture that comes a little later. Until then, or when there is none, the icon says what it is. */
@Composable
fun Picture(
    key: Any,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    scale: ContentScale = ContentScale.Crop,
    load: suspend () -> ImageBitmap?,
) {
    val picture by produceState<ImageBitmap?>(null, key) { value = load() }
    Box(
        modifier
            .clip(RoundedCornerShape(Corner.control))
            .background(MaterialTheme.colorScheme.surfaceContainer),
        Alignment.Center,
    ) {
        when (val now = picture) {
            null ->
                Icon(
                    painterResource(icon),
                    null,
                    Modifier.size(Size.icon),
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            else -> Image(now, null, Modifier.fillMaxSize(), contentScale = scale)
        }
    }
}

/** A short text on a picture. */
@Composable
fun Badge(
    text: String,
    modifier: Modifier = Modifier,
) = Text(
    text,
    modifier
        .padding(Space.xs)
        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(Corner.small))
        .padding(horizontal = Space.xs),
    color = MaterialTheme.colorScheme.onSurface,
    style = MaterialTheme.typography.labelMedium,
)

/** Done, saved or chosen, on a picture. */
@Composable
fun CheckMark(modifier: Modifier = Modifier) =
    Icon(
        painterResource(R.drawable.ic_check),
        null,
        modifier
            .padding(Space.xs)
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(Corner.small)),
        MaterialTheme.colorScheme.onPrimary,
    )

/** Says that a picture is a video. It has its own background, so it is clear on every picture. */
@Composable
fun PlayMark(modifier: Modifier = Modifier) =
    Icon(
        painterResource(R.drawable.ic_play_circle),
        null,
        modifier.background(MaterialTheme.colorScheme.surface, CircleShape),
        MaterialTheme.colorScheme.primary,
    )
