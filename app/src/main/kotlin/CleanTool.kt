package com.wakit.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wakit.app.clean.CleanActions
import com.wakit.app.clean.CleanState
import com.wakit.app.clean.CleanViewModel
import com.wakit.app.clean.Moved
import com.wakit.app.clean.Target
import com.wakit.app.clean.isVideo
import com.wakit.app.share.viewFile
import com.wakit.app.ui.rememberFeel
import kotlinx.coroutines.launch

/** A picture big enough for the whole screen. */
private const val BIG_PX = 1440

/** Connects Clean up with Android: the folder, the message with Undo, and opening a file. */
@Composable
fun cleanActions(
    app: WakitApp,
    model: CleanViewModel,
    state: CleanState,
    activity: MainActivity,
    stack: ScreenStack,
    say: Say,
    askToNotify: () -> Unit = {},
): CleanActions {
    val scope = rememberCoroutineScope()
    val feel = rememberFeel()
    val openFolder = rememberFolderPicker(app.folders, activity, say, model::look)
    WhileShown(stack.top == Screen.CLEAN, model::look)
    WhileShown(stack.top == Screen.HOME, model::recall)
    val saved =
        app.settings.state
            .collectAsStateWithLifecycle()
            .value
    LaunchedEffect(saved.junkMonths) { model.setMonths(saved.junkMonths) }
    LaunchedEffect(saved.junkVideos) { model.setVideos(saved.junkVideos) }
    LaunchedEffect(state.moved) {
        val moved = state.moved ?: return@LaunchedEffect
        model.onMovedShown()
        scope.launch {
            val batch = moved.batch?.takeIf { moved.count > 0 }
            val undo = if (batch == null) null else activity.getString(R.string.undo)
            if (say(activity.textFor(moved), undo, isGood = moved.failed == 0) && batch != null) model.undo(batch)
        }
    }
    return CleanActions(
        onBack = stack::back,
        onOpenFolder = { openFolder(state.app) },
        onApp = model::choose,
        onToggle = { id ->
            feel.turned(id !in state.chosen)
            model.toggle(id)
        },
        onChooseOnly = model::chooseOnly,
        onMoveToBin = model::moveToBin,
        onRestore = model::restoreChosen,
        onDeleteForever = model::deleteForever,
        onFindJunk = { again ->
            // Without the permission Android keeps the progress of the look to itself
            askToNotify()
            model.findJunk(again)
        },
        onStopMoving = model::stopMoving,
        onStopSearch = model::stopSearch,
        onMonths = app.settings::setJunkMonths,
        onVideos = app.settings::setJunkVideos,
        onOpenFile = { file ->
            val isOpen = activity.tryToOpen(viewFile(file.link.toUri(), file.mime))
            if (!isOpen) scope.launch { say(activity.getString(R.string.share_failed)) }
        },
        picture = { file, isBig -> app.thumbs.load(file.link, file.isVideo, if (isBig) BIG_PX else SMALL_PX) },
    )
}

/** What did not work is more important than what did. */
private fun MainActivity.textFor(moved: Moved): String {
    val (text, count) =
        when {
            moved.failed > 0 && moved.to == Target.GONE -> R.plurals.not_deleted to moved.failed
            moved.failed > 0 -> R.plurals.not_moved to moved.failed
            moved.to == Target.BIN -> R.plurals.moved_to_bin to moved.count
            moved.to == Target.BACK -> R.plurals.restored to moved.count
            else -> R.plurals.deleted to moved.count
        }
    return resources.getQuantityString(text, count, count)
}
