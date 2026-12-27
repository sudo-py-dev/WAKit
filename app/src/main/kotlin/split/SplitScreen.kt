package com.wakit.app.split

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.R
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import kotlinx.coroutines.delay

class SplitActions(
    val onBack: () -> Unit = {},
    val onChoose: () -> Unit = {},
    val onLength: (Long) -> Unit = {},
    val onQuality: (Quality) -> Unit = {},
    val onSend: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val frame: suspend (uri: String, atMs: Long) -> ImageBitmap? = { _, _ -> null },
)

@Composable
fun SplitScreen(
    opening: Opening,
    state: SplitState,
    hasWhatsApp: Boolean,
    actions: SplitActions,
) {
    val job = state.job
    when {
        opening == Opening.Now ->
            Page(stringResource(R.string.split_video), onBack = actions.onBack) { Centered(it) { LateLoading() } }
        opening is Opening.Failed -> Empty(R.drawable.ic_error, messageFor(opening.problem), actions)
        job == null -> Empty(R.drawable.ic_movie, stringResource(R.string.no_video), actions)
        else ->
            Page(
                stringResource(R.string.split_video),
                onBack = actions.onBack,
                bottom = { SplitButtons(state, hasWhatsApp, actions) },
            ) { PartsGrid(job, state, actions, it) }
    }
}

@Composable
private fun Empty(
    icon: Int,
    text: String,
    actions: SplitActions,
) = Page(
    stringResource(R.string.split_video),
    onBack = actions.onBack,
    bottom = { MainButton(stringResource(R.string.choose_video), actions.onChoose) },
) { modifier ->
    Centered(modifier) {
        Icon(painterResource(icon), null, Modifier.size(Size.touchMin), MaterialTheme.colorScheme.primary)
        Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Centered(
    modifier: Modifier,
    content: @Composable () -> Unit,
) = Box(modifier, Alignment.Center) {
    Column(
        Modifier.fillMaxWidth().padding(Space.xl),
        Arrangement.spacedBy(Space.l),
        Alignment.CenterHorizontally,
    ) { content() }
}

/** Waits a moment first, so quick loading does not blink. */
@Composable
private fun LateLoading() {
    val show by produceState(false) {
        delay(300)
        value = true
    }
    val name = stringResource(R.string.opening_video)
    if (show) CircularProgressIndicator(Modifier.semantics { contentDescription = name })
}
