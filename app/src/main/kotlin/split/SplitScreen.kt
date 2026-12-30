package com.wakit.app.split

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.Centered
import com.wakit.app.ui.FeelTheEnd
import com.wakit.app.ui.LateLoading
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page

class SplitActions(
    val onBack: () -> Unit = {},
    val onChoose: () -> Unit = {},
    val onLength: (Long) -> Unit = {},
    val onQuality: (Quality) -> Unit = {},
    val onSend: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val frame: suspend (SplitJob, Part) -> ImageBitmap? = { _, _ -> null },
)

@Composable
fun SplitScreen(
    opening: Opening,
    state: SplitState,
    hasWhatsApp: Boolean,
    actions: SplitActions,
) {
    val job = state.job
    FeelTheEnd(state.isBusy, state.isGood)
    when {
        opening == Opening.Now ->
            Page(stringResource(R.string.split_video), onBack = actions.onBack) {
                Centered(it) { LateLoading(stringResource(R.string.opening_video)) }
            }
        opening is Opening.Failed -> Empty(R.drawable.ic_error, messageFor(opening.problem), actions)
        state.isLost -> Empty(R.drawable.ic_error, messageFor(Problem.VIDEO_GONE), actions)
        job == null -> Empty(R.drawable.ic_movie, stringResource(R.string.no_video), actions)
        else ->
            Page(
                stringResource(R.string.split_video),
                onBack = actions.onBack,
                bottom = { SplitButtons(state, hasWhatsApp, actions) },
            ) { PartsView(job, state, actions, it) }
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
    bottom = { MainButton(R.drawable.ic_video_library, stringResource(R.string.choose_video), actions.onChoose) },
) { modifier ->
    Message(icon, text, modifier)
}
