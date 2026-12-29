package com.wakit.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import com.wakit.app.share.WhatsApp
import com.wakit.app.share.sendMedia
import com.wakit.app.status.Status
import com.wakit.app.status.StatusActions
import com.wakit.app.status.StatusState
import com.wakit.app.status.StatusViewModel
import com.wakit.app.work.Tally
import kotlinx.coroutines.launch

const val SMALL_PX = 320
private const val BIG_PX = 1080

/** Connects Status saver with Android: the folder, saving, and sharing. */
@Composable
fun statusActions(
    app: WakitApp,
    model: StatusViewModel,
    state: StatusState,
    activity: MainActivity,
    stack: ScreenStack,
    say: Say,
): StatusActions {
    val scope = rememberCoroutineScope()
    var waiting by rememberSaveable { mutableStateOf(emptyList<String>()) } // why: kept behind Android's question
    val save = rememberSave(activity, say) { model.save(state.new.filter { it.link in waiting }) }
    val openFolder = rememberFolderPicker(app.folders, activity, say, model::look)

    fun send(
        statuses: List<Status>,
        with: WhatsApp?,
    ) {
        if (statuses.isEmpty()) return
        val mime = statuses.map { it.mime }.distinct().singleOrNull() ?: "*/*"
        val isOpen = activity.tryToOpen(sendMedia(statuses.map { it.link.toUri() }, mime, with))
        if (!isOpen) scope.launch { say(activity.getString(R.string.share_failed)) }
    }

    WhileShown(stack.top == Screen.STATUS || stack.top == Screen.HOME, model::look)
    LaunchedEffect(state.result) {
        val result = state.result ?: return@LaunchedEffect
        model.onResultShown()
        scope.launch { say(activity.textFor(result), isGood = result.failed == 0) }
    }
    return StatusActions(
        onBack = stack::back,
        onOpenFolder = { openFolder(state.app) },
        onApp = model::choose,
        onShowSaved = model::showSaved,
        onFilter = model::show,
        onToggle = model::toggle,
        onChooseAll = model::chooseAll,
        onChooseNone = model::chooseNone,
        onSave = { statuses ->
            waiting = statuses.map { it.link }
            save()
        },
        onStopSaving = model::stopSaving,
        onShare = { send(it, null) },
        onBroken = { scope.launch { say(activity.getString(R.string.video_broken)) } },
        onPostAgain = { send(listOf(it), state.app) },
        picture = { status, isBig -> app.thumbs.load(status.link, status.isVideo, if (isBig) BIG_PX else SMALL_PX) },
    )
}

private fun MainActivity.textFor(result: Tally): String {
    val (text, count) =
        if (result.failed > 0) R.plurals.not_saved to result.failed else R.plurals.saved_count to result.done
    return resources.getQuantityString(text, count, count)
}
