package com.wakit.app.status

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.Beside
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.Picture
import com.wakit.app.ui.PlayMark
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.VideoPlayer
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
    var playing by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps the open video in here
    val status = statuses[pager.currentPage.coerceIn(statuses.indices)]
    playing?.let { link ->
        return VideoPlayer(link, {
            playing = null
            actions.onBroken()
        }) { playing = null }
    }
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
                if (shown.isVideo) {
                    PlayMark(Modifier.size(Size.logo))
                    val play = stringResource(R.string.play)
                    Box(Modifier.fillMaxSize().clickable(onClickLabel = play) { playing = shown.link })
                }
            }
        }
    }
}

@Composable
private fun ViewerButtons(
    status: Status,
    isSaving: Boolean,
    actions: StatusActions,
) {
    if (status.isSaved) {
        MainButton(R.drawable.ic_check, stringResource(R.string.saved), {}, enabled = false)
    } else {
        val save = { actions.onSave(listOf(status)) }
        MainButton(R.drawable.ic_download, stringResource(R.string.save), save, enabled = !isSaving)
    }
    Beside(
        {
            SideButton(
                R.drawable.ic_repeat,
                stringResource(R.string.post_again),
                { actions.onPostAgain(status) },
                it,
            )
        },
        { SideButton(R.drawable.ic_share, stringResource(R.string.share), { actions.onShare(listOf(status)) }, it) },
    )
}
