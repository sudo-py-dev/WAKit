package com.wakit.app.ui

import android.text.format.DateUtils
import android.view.View
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.wakit.app.R
import com.wakit.app.ui.theme.OnPicture
import com.wakit.app.ui.theme.Space
import kotlinx.coroutines.delay

private const val LOOK_EACH_MS = 200L
private const val HIDE_AFTER_MS = 3_000L

/** The video on the whole screen, black around it. A press shows or hides the buttons, and Back closes it. */
@Composable
fun VideoPlayer(
    link: String,
    onBroken: () -> Unit,
    onClose: () -> Unit,
) = Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
    HideBars()
    var shape by remember { mutableStateOf<Float?>(null) } // why: only Android's player knows the size of the video
    var player by remember { mutableStateOf<VideoView?>(null) } // why: Android's player is made later
    var isPlaying by rememberSaveable { mutableStateOf(true) } // why: Compose keeps it after rotation
    var atMs by rememberSaveable { mutableIntStateOf(0) } // why: the same
    var showsButtons by rememberSaveable { mutableStateOf(true) } // why: the same

    LaunchedEffect(isPlaying, player, shape) {
        while (isPlaying) {
            player?.takeIf { shape != null && it.isPlaying }?.let { atMs = it.currentPosition }
            delay(LOOK_EACH_MS)
        }
    }
    LaunchedEffect(isPlaying, showsButtons) {
        if (isPlaying && showsButtons) {
            delay(HIDE_AFTER_MS)
            showsButtons = false
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(OnPicture.screen)
            .clickable(onClickLabel = stringResource(R.string.show_buttons)) { showsButtons = !showsButtons },
        Alignment.Center,
    ) {
        AndroidView(
            factory = { context ->
                VideoView(context).apply {
                    setOnPreparedListener {
                        if (it.videoWidth > 0) shape = it.videoWidth.toFloat() / it.videoHeight
                        seekTo(atMs)
                        if (isPlaying) start()
                    }
                    setOnCompletionListener {
                        isPlaying = false
                        atMs = 0
                        seekTo(0)
                        showsButtons = true
                    }
                    // Android shows no window of its own
                    setOnErrorListener { _, _, _ ->
                        onBroken()
                        true
                    }
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    setVideoURI(link.toUri())
                    player = this
                }
            },
            // Without its shape the player would only be as big as the video's own dots
            modifier = shape?.let { Modifier.aspectRatio(it) } ?: Modifier.fillMaxSize(),
            onRelease = VideoView::stopPlayback,
        )
        if (shape == null) CircularProgressIndicator(color = OnPicture.sign)
        if (showsButtons) {
            PlayerButtons(
                isPlaying = isPlaying,
                atMs = atMs,
                allMs = if (shape == null) 0 else player?.duration ?: 0,
                onPlay = {
                    isPlaying = !isPlaying
                    player?.run { if (isPlaying) start() else pause() }
                },
                onSeek = {
                    atMs = it
                    player?.seekTo(it)
                },
                onClose = onClose,
            )
        }
    }
}

/** What lies on the video: close, play or pause, and the time. */
@Composable
internal fun PlayerButtons(
    isPlaying: Boolean,
    atMs: Int,
    allMs: Int,
    onPlay: () -> Unit,
    onSeek: (Int) -> Unit,
    onClose: () -> Unit,
) = CompositionLocalProvider(LocalContentColor provides OnPicture.sign) {
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(Space.l)) {
        val round = Modifier.background(OnPicture.back, CircleShape)
        IconAction(R.drawable.ic_close, stringResource(R.string.close), round.align(Alignment.TopStart), onClose)
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(OnPicture.back, ControlShape)
                .padding(end = Space.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow
            IconAction(icon, stringResource(if (isPlaying) R.string.pause else R.string.play), onClick = onPlay)
            Text(DateUtils.formatElapsedTime(atMs / 1_000L))
            val name = stringResource(R.string.video_place)
            val end = allMs.coerceAtLeast(1).toFloat()
            val slider = rememberSliderState(atMs.toFloat(), trackRange = 0f..end)
            slider.value = atMs.toFloat().coerceIn(0f, end)
            Slider(
                state = slider,
                onValueChange = { onSeek(it.toInt()) },
                modifier = Modifier.weight(1f).padding(horizontal = Space.m).semantics { contentDescription = name },
                colors =
                    SliderDefaults.colors(
                        thumbColor = OnPicture.sign,
                        activeTrackColor = OnPicture.sign,
                        inactiveTrackColor = OnPicture.line,
                    ),
            )
            Text(DateUtils.formatElapsedTime(allMs / 1_000L))
        }
    }
}

/** The clock and Android's buttons go away. A swipe from the edge brings them back for a moment. */
@Composable
private fun HideBars() {
    val view = LocalView.current
    LaunchedEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).run {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
