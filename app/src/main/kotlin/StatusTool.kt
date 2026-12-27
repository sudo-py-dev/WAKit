package com.wakit.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.wakit.app.share.WhatsApp
import com.wakit.app.share.sendMedia
import com.wakit.app.status.SaveResult
import com.wakit.app.status.Status
import com.wakit.app.status.StatusActions
import com.wakit.app.status.StatusState
import com.wakit.app.status.StatusViewModel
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
    val askToSave =
        rememberLauncherForActivityResult(RequestPermission()) { allowed ->
            if (allowed) {
                model.save(state.new.filter { it.link in waiting })
            } else {
                scope.launch { say(activity.getString(R.string.problem_permission)) }
            }
        }
    val openFolder = rememberFolderPicker(app.folders, activity, say, model::look)

    fun save(statuses: List<Status>) {
        val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
        val isAllowed = ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT < 29 && !isAllowed) {
            waiting = statuses.map { it.link }
            askToSave.launch(permission)
        } else {
            model.save(statuses)
        }
    }

    fun send(
        statuses: List<Status>,
        with: WhatsApp?,
    ) {
        if (statuses.isEmpty()) return
        val mime = statuses.map { it.mime }.distinct().singleOrNull() ?: "*/*"
        val isOpen = activity.tryToOpen(sendMedia(statuses.map { it.link.toUri() }, mime, with))
        if (!isOpen) scope.launch { say(activity.getString(R.string.share_failed)) }
    }

    WhileShown(stack.top == Screen.STATUS, model::look)
    LaunchedEffect(state.result) {
        val result = state.result ?: return@LaunchedEffect
        model.onResultShown()
        scope.launch { say(activity.textFor(result)) }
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
        onSave = ::save,
        onShare = { send(it, null) },
        onPostAgain = { send(listOf(it), state.app) },
        picture = { status, isBig -> app.thumbs.load(status.link, status.isVideo, if (isBig) BIG_PX else SMALL_PX) },
    )
}

private fun MainActivity.textFor(result: SaveResult): String {
    val (text, count) =
        if (result.failed > 0) R.plurals.not_saved to result.failed else R.plurals.saved_count to result.saved
    return resources.getQuantityString(text, count, count)
}
