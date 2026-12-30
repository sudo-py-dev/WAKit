package com.wakit.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.wakit.app.share.WhatsApp
import com.wakit.app.share.sendMedia
import com.wakit.app.split.Next
import com.wakit.app.split.Opening
import com.wakit.app.split.SplitActions
import com.wakit.app.split.SplitViewModel
import com.wakit.app.split.nextGroup
import kotlinx.coroutines.launch

private const val FRAME_PX = 480

/** Connects Split video with Android: the video picker, permissions and WhatsApp. */
@Composable
fun splitActions(
    app: WakitApp,
    model: SplitViewModel,
    activity: MainActivity,
    stack: ScreenStack,
    say: Say,
    askToNotify: () -> Unit,
): SplitActions {
    val scope = rememberCoroutineScope()
    val opening by model.opening.collectAsStateWithLifecycle()
    val split by app.splitter.state.collectAsStateWithLifecycle()

    /** On the first screen the video is cut at once, because there is nothing to choose. */
    val picker =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            if (uri != null) {
                val isHome = stack.top == Screen.HOME
                if (!isHome) stack.open(Screen.SPLIT)
                model.open(uri, cutsNow = isHome)
                if (isHome) askToNotify()
            }
        }

    fun openWhatsApp() {
        val now = app.splitter.state.value
        val job = now.job?.takeIf { now.isReady && !now.isBusy && it.next == Next.SEND } ?: return
        val group = nextGroup(job.sent, job.parts.size)
        val files = group.map { activity.linkTo(app.splitter.file(job, it)) }
        if (activity.tryToOpen(sendMedia(files, "video/mp4", job.target ?: WhatsApp.REGULAR))) {
            app.splitter.onSent(group.last)
        } else {
            app.splitter.cancel()
            scope.launch { say(activity.getString(R.string.whatsapp_missing)) }
        }
    }

    fun notifyIfNeeded() {
        if (!app.splitter.state.value.isReady) askToNotify()
    }

    val send =
        rememberWithWhatsApp(app, activity) { with ->
            app.splitter.start(Next.SEND, with)
            if (stack.top == Screen.HOME) openWhatsApp()
            notifyIfNeeded()
        }
    val save =
        rememberSave(activity, say) {
            app.splitter.start(Next.SAVE)
            notifyIfNeeded()
        }

    // The reason and the way out are on the screen of the tool. Only when it fails, so Back stays Back
    LaunchedEffect(opening) {
        if (opening is Opening.Failed && stack.top == Screen.HOME) stack.open(Screen.SPLIT)
    }
    // Opens WhatsApp when the parts are ready, but only while the person looks at them
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(split, stack.top) {
        if (stack.top == Screen.SPLIT) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { openWhatsApp() }
    }
    return SplitActions(
        onBack = {
            model.close()
            stack.back()
        },
        onChoose = { picker.launch(PickVisualMediaRequest(PickVisualMedia.VideoOnly)) },
        onLength = app.splitter::setLength,
        onQuality = app.splitter::setQuality,
        onSend = send,
        onSave = save,
        onCancel = app.splitter::cancel,
        frame = { job, part ->
            // Without the video, a finished part shows itself
            val hasVideo = app.splitter.state.value.hasVideo
            val file = app.splitter.file(job, part.number)
            val from = if (hasVideo) job.video.uri to part.startMs else "${file.toUri()}" to 0L
            app.videos.frame(from.first, from.second, FRAME_PX)?.asImageBitmap()
        },
    )
}
