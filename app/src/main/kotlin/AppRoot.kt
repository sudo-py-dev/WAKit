package com.wakit.app

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.wakit.app.crash.Place
import com.wakit.app.settings.SettingsActions
import com.wakit.app.settings.chooseLanguage
import com.wakit.app.settings.chosenLanguage
import com.wakit.app.share.WhatsApp
import com.wakit.app.share.installedWhatsApps
import com.wakit.app.share.sendMedia
import com.wakit.app.split.Next
import com.wakit.app.split.SplitActions
import com.wakit.app.split.nextGroup
import com.wakit.app.ui.rememberFeel
import com.wakit.app.ui.theme.AppTheme
import kotlinx.coroutines.launch

private const val FRAME_PX = 480

/** Connects the screens with Android: the video picker, permissions, WhatsApp and links. */
@Composable
fun AppRoot(
    app: WakitApp,
    models: Models,
    activity: MainActivity,
    showSplit: Boolean,
    onSplitShown: () -> Unit,
    showClean: Boolean = false,
    onCleanShown: () -> Unit = {},
    sharedStickers: List<android.net.Uri> = emptyList(),
    onStickersShown: () -> Unit = {},
) {
    val model = models.split
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val opening by model.opening.collectAsStateWithLifecycle()
    val split by app.splitter.state.collectAsStateWithLifecycle()
    val status by models.status.state.collectAsStateWithLifecycle()
    val clean by models.clean.state.collectAsStateWithLifecycle()
    val stack = rememberSaveable(saver = ScreenStack.Saver) { ScreenStack.startingWith(Screen.HOME) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val installed = installedWhatsApps(activity)
    val feel = rememberFeel()
    val say = remember(snackbar, feel) { Say(snackbar, feel) }

    fun tell(text: Int) = scope.launch { say(activity.getString(text)) }

    val picker =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            if (uri != null) {
                stack.open(Screen.SPLIT)
                model.open(uri)
            }
        }
    // A "no" is a normal answer: the work goes on, only without a message at the end
    val askToNotify = rememberLauncherForActivityResult(RequestPermission()) {}

    fun askToNotifyIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && !activity.isAllowed(Manifest.permission.POST_NOTIFICATIONS)) {
            askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun notifyIfAllowed() {
        if (!split.isReady) askToNotifyIfNeeded()
    }

    val send =
        rememberWithWhatsApp(app, activity) { with ->
            app.splitter.start(Next.SEND, with)
            notifyIfAllowed()
        }
    val save =
        rememberSave(activity, say) {
            app.splitter.start(Next.SAVE)
            notifyIfAllowed()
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
            tell(R.string.whatsapp_missing)
        }
    }

    LaunchedEffect(sharedStickers) {
        if (sharedStickers.isNotEmpty()) stack.open(Screen.STICKERS)
    }
    LaunchedEffect(showSplit) {
        if (showSplit) {
            stack.open(Screen.SPLIT)
            onSplitShown()
        }
    }
    LaunchedEffect(showClean) {
        if (showClean) {
            stack.open(Screen.CLEAN)
            onCleanShown()
        }
    }
    // Opens WhatsApp when the parts are ready, but only while the person looks at them
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(split, stack.top) {
        if (stack.top == Screen.SPLIT) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { openWhatsApp() }
    }

    SideEffect { Place.screen = stack.top.name }
    AppTheme(settings.appearance) {
        Box(Modifier.fillMaxSize()) {
            AppScreens(
                stack = stack,
                shown = Shown(opening, split, settings, chosenLanguage(activity, settings), installed, status, clean),
                splitActions =
                    SplitActions(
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
                    ),
                statusActions = statusActions(app, models.status, status, activity, stack, say),
                cleanActions =
                    cleanActions(app, models.clean, clean, activity, stack, say, askToNotify = ::askToNotifyIfNeeded),
                settingsActions =
                    SettingsActions(
                        onAppearance = app.settings::setAppearance,
                        onLanguage = { chooseLanguage(activity, app.settings, it) },
                        onPartSeconds = app.settings::setPartSeconds,
                        onQuality = app.settings::setQuality,
                        onSendWith = app.settings::setSendWith,
                        onJunkVideos = app.settings::setJunkVideos,
                    ),
                smallTool = { screen ->
                    when (screen) {
                        Screen.CHAT -> ChatTool(app, activity, say, stack::back)
                        Screen.FIT -> FitTool(app, activity, say, stack::back)
                        Screen.STICKERS -> StickerTool(app, activity, say, sharedStickers, onStickersShown, stack::back)
                        Screen.EXTRA -> ExtraTool(activity, say, stack::back)
                        else -> Unit
                    }
                },
                onLink = { link ->
                    if (!activity.tryToOpen(Intent(Intent.ACTION_VIEW, link.toUri()))) tell(R.string.no_browser)
                },
            )
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
}
