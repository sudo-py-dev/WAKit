package com.wakit.app.status

import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.wakit.app.R
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.Picture
import com.wakit.app.ui.PlayMark
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

/** One status, big. A swipe shows the next one. */
@Composable
fun StatusViewer(
    statuses: List<Status>,
    open: String,
    isSaving: Boolean,
    actions: StatusActions,
    onShown: (String) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val pager = rememberPagerState(statuses.indexOfFirst { it.link == open }.coerceAtLeast(0)) { statuses.size }
    val now by rememberUpdatedState(statuses)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page -> now.getOrNull(page)?.let { onShown(it.link) } }
    }
    val status = statuses[pager.currentPage.coerceIn(statuses.indices)]
    Page(
        stringResource(R.string.page_of, pager.currentPage + 1, statuses.size),
        onBack = onClose,
        bottom = { ViewerButtons(status, isSaving, actions) },
    ) { modifier ->
        HorizontalPager(pager, modifier, key = { statuses[it].link }, pageSpacing = Space.l) { page ->
            val shown = statuses[page]
            val name = stringResource(if (shown.isVideo) R.string.video else R.string.photo)
            Box(Modifier.fillMaxSize().semantics { contentDescription = name }, Alignment.Center) {
                val icon = if (shown.isVideo) R.drawable.ic_movie else R.drawable.ic_image
                Picture(shown.link, icon, Modifier.fillMaxSize(), ContentScale.Fit) { actions.picture(shown, true) }
                if (shown.isVideo && page == pager.settledPage) Video(shown.link)
            }
        }
    }
}

@Composable
private fun Video(link: String) {
    var isPlaying by remember(link) { mutableStateOf(false) } // why: it starts only when the person presses
    var player by remember(link) { mutableStateOf<VideoView?>(null) } // why: Android's player is made later
    Box(
        Modifier
            .fillMaxSize()
            .clickable(onClickLabel = stringResource(R.string.play_or_pause)) {
                isPlaying = !isPlaying
                player?.run { if (isPlaying) start() else pause() }
            },
        Alignment.Center,
    ) {
        // The player covers the picture, so it comes only with the first press
        if (isPlaying || player != null) {
            AndroidView(
                factory = { context ->
                    VideoView(context).apply {
                        setVideoURI(link.toUri())
                        setOnCompletionListener { isPlaying = false }
                        // A broken video: the picture stays, and Android shows no window of its own
                        setOnErrorListener { _, _, _ ->
                            isPlaying = false
                            true
                        }
                        start()
                        player = this
                    }
                },
                onRelease = VideoView::stopPlayback,
            )
        }
        if (!isPlaying) {
            PlayMark(Modifier.size(Size.logo))
        }
    }
}

@Composable
private fun ViewerButtons(
    status: Status,
    isSaving: Boolean,
    actions: StatusActions,
) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    if (status.isSaved) {
        MainButton(stringResource(R.string.saved), {}, enabled = false)
    } else {
        MainButton(stringResource(R.string.save), { actions.onSave(listOf(status)) }, enabled = !isSaving)
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
        QuietButton(stringResource(R.string.post_again), { actions.onPostAgain(status) })
        QuietButton(stringResource(R.string.share), { actions.onShare(listOf(status)) })
    }
}
