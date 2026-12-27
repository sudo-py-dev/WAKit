package com.wakit.app.ui

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.theme.OnPicture
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

/** What lies on the video: close, play or pause, and the time. */
@OptIn(ExperimentalLayoutApi::class) // the room of the bars, also while they are hidden
@Composable
internal fun PlayerButtons(
    isPlaying: Boolean,
    atMs: Int,
    allMs: Int,
    onPlay: () -> Unit,
    onSeek: (Int) -> Unit,
    onClose: () -> Unit,
) = CompositionLocalProvider(LocalContentColor provides OnPicture.sign) {
    // The bars come back with a swipe, so the buttons are never in their place
    val bars = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
    Box(Modifier.fillMaxSize().windowInsetsPadding(bars).padding(Space.l)) {
        val round = Modifier.background(OnPicture.back, CircleShape)
        IconAction(R.drawable.ic_close, stringResource(R.string.close), round.align(Alignment.TopStart), onClose)
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = Size.contentMax)
                .fillMaxWidth()
                .background(OnPicture.back, ControlShape)
                .padding(Space.l, Space.s),
        ) {
            VideoPlace(atMs, allMs, onSeek)
            Row(Modifier.atEdge(start = true), verticalAlignment = Alignment.CenterVertically) {
                val icon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow
                IconAction(icon, stringResource(if (isPlaying) R.string.pause else R.string.play), onClick = onPlay)
                Text(DateUtils.formatElapsedTime(atMs / 1_000L), Modifier.weight(1f))
                Text(DateUtils.formatElapsedTime(allMs / 1_000L))
            }
        }
    }
}

/** On a line of its own, so it is long enough for a finger on each phone. */
@Composable
private fun VideoPlace(
    atMs: Int,
    allMs: Int,
    onSeek: (Int) -> Unit,
) {
    val name = stringResource(R.string.video_place)
    val end = allMs.coerceAtLeast(1).toFloat()
    val slider = rememberSliderState(atMs.toFloat(), trackRange = 0f..end)
    slider.value = atMs.toFloat().coerceIn(0f, end)
    Slider(
        state = slider,
        onValueChange = { onSeek(it.toInt()) },
        modifier = Modifier.semantics { contentDescription = name },
        colors =
            SliderDefaults.colors(
                thumbColor = OnPicture.sign,
                activeTrackColor = OnPicture.sign,
                inactiveTrackColor = OnPicture.line,
            ),
    )
}
