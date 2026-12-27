package com.wakit.app.split

import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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

@Composable
fun Frame(
    job: SplitJob,
    atMs: Long,
    actions: SplitActions,
    scale: ContentScale,
) {
    val picture by produceState<ImageBitmap?>(null, job.video.uri, atMs) { value = actions.frame(job.video.uri, atMs) }
    Box(
        Modifier
            .fillMaxSize()
            .clip(
                RoundedCornerShape(Corner.control),
            ).background(MaterialTheme.colorScheme.surfaceContainer),
        Alignment.Center,
    ) {
        when (val now = picture) {
            null ->
                Icon(
                    painterResource(R.drawable.ic_movie),
                    null,
                    Modifier.size(Size.icon),
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            else -> Image(now, null, Modifier.fillMaxSize(), contentScale = scale)
        }
    }
}

@Composable
fun Time(
    ms: Long,
    modifier: Modifier,
) = CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
    Text(
        DateUtils.formatElapsedTime(ms / 1_000),
        modifier
            .padding(Space.xs)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(Corner.small))
            .padding(horizontal = Space.xs),
        style = MaterialTheme.typography.labelMedium,
    )
}
