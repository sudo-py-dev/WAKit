package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.wakit.app.R
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Motion
import com.wakit.app.ui.theme.OnPicture
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Stage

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
            .clip(RoundedCornerShape(Corner.picture))
            .background(
                if (scale == ContentScale.Fit &&
                    picture != null
                ) {
                    Color.Transparent
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            ),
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
        .background(OnPicture.back, RoundedCornerShape(Corner.small))
        .padding(horizontal = Space.s, vertical = Space.hair),
    color = OnPicture.sign,
    style = MaterialTheme.typography.labelMedium,
)

/** Done, saved or chosen, on a picture. */
@Composable
fun CheckMark(modifier: Modifier = Modifier) {
    val grown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grown.animateTo(1f, Motion.done()) }
    Icon(
        painterResource(R.drawable.ic_check),
        null,
        modifier
            .padding(Space.s)
            .graphicsLayer {
                scaleX = grown.value
                scaleY = grown.value
            }.background(Stage.main, CircleShape),
        Stage.onMain,
    )
}

/** Says that a press here shows the file big. It has the size and the place of [CheckMark], in the other corner. */
@Composable
fun BigMark(modifier: Modifier = Modifier) =
    Icon(
        painterResource(R.drawable.ic_open_in_full),
        null,
        modifier.size(Size.icon).background(OnPicture.back, CircleShape).padding(Space.xs),
        OnPicture.sign,
    )

/** Says that a picture is a video. Its dark circle makes it clear on every picture. */
@Composable
fun PlayMark(modifier: Modifier = Modifier) =
    Icon(
        painterResource(R.drawable.ic_play_arrow),
        null,
        modifier.background(OnPicture.back, CircleShape).padding(Space.xs),
        OnPicture.sign,
    )
