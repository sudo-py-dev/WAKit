package com.wakit.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.wakit.app.settings.SettingsActions
import com.wakit.app.settings.chooseLanguage
import com.wakit.app.settings.chosenLanguage
import com.wakit.app.share.WhatsApp
import com.wakit.app.share.installedWhatsApps
import com.wakit.app.share.sendVideos
import com.wakit.app.split.Next
import com.wakit.app.split.SplitActions
import com.wakit.app.split.SplitViewModel
import com.wakit.app.split.nextGroup
import com.wakit.app.ui.ChoiceDialog
import com.wakit.app.ui.theme.AppTheme
import kotlinx.coroutines.launch

private const val FRAME_PX = 480

/** Connects the screens with Android: the video picker, permissions, WhatsApp and links. */
@Composable
fun AppRoot(
    app: WakitApp,
    model: SplitViewModel,
    activity: MainActivity,
    showSplit: Boolean,
    onSplitShown: () -> Unit,
) {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val opening by model.opening.collectAsStateWithLifecycle()
    val split by app.splitter.state.collectAsStateWithLifecycle()
    val stack = rememberSaveable(saver = ScreenStack.Saver) { ScreenStack.startingWith(Screen.HOME) }
    var asksWhichApp by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open dialog in here
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val installed = installedWhatsApps(activity)
    val texts =
        listOf(R.string.no_browser, R.string.whatsapp_missing, R.string.problem_permission).associateWith {
            stringResource(it)
        }

    fun tell(text: Int) = scope.launch { snackbar.showSnackbar(texts.getValue(text)) }

    val picker =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            if (uri != null) {
                stack.open(Screen.SPLIT)
                model.open(uri)
            }
        }
    // A "no" is a normal answer: the work goes on, only without a message at the end
    val askToNotify = rememberLauncherForActivityResult(RequestPermission()) {}
    val askToSave =
        rememberLauncherForActivityResult(RequestPermission()) { allowed ->
            if (allowed) app.splitter.start(Next.SAVE) else tell(R.string.problem_permission)
        }

    fun isAllowed(permission: String) =
        ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED

    fun notifyIfAllowed() {
        val isNew = Build.VERSION.SDK_INT >= 33
        if (isNew && !split.isReady && !isAllowed(Manifest.permission.POST_NOTIFICATIONS)) {
            askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun send(with: WhatsApp) {
        app.splitter.start(Next.SEND, with)
        notifyIfAllowed()
    }

    fun onSend() {
        val known = settings.sendWith?.takeIf { it in installed } ?: installed.singleOrNull()
        if (known != null) send(known) else asksWhichApp = true
    }

    fun onSave() {
        if (Build.VERSION.SDK_INT < 29 && !isAllowed(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            askToSave.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            app.splitter.start(Next.SAVE)
            notifyIfAllowed()
        }
    }

    fun openWhatsApp() {
        val now = app.splitter.state.value
        val job = now.job?.takeIf { now.isReady && !now.isBusy && it.next == Next.SEND } ?: return
        val group = nextGroup(job.sent, job.parts.size)
        val files =
            group.map {
                FileProvider.getUriForFile(activity, "${activity.packageName}.files", app.splitter.file(job, it))
            }
        try {
            activity.startActivity(sendVideos(files, job.target ?: WhatsApp.REGULAR))
            app.splitter.onSent(group.last)
        } catch (_: ActivityNotFoundException) {
            app.splitter.cancel()
            tell(R.string.whatsapp_missing)
        }
    }

    LaunchedEffect(showSplit) {
        if (showSplit) {
            stack.open(Screen.SPLIT)
            onSplitShown()
        }
    }
    // Opens WhatsApp when the parts are ready, but only while the person looks at them
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(split, stack.top) {
        if (stack.top == Screen.SPLIT) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { openWhatsApp() }
    }

    AppTheme(settings.appearance) {
        Box(Modifier.fillMaxSize()) {
            AppScreens(
                stack = stack,
                shown = Shown(opening, split, settings, chosenLanguage(activity, settings), installed.isNotEmpty()),
                splitActions =
                    SplitActions(
                        onBack = {
                            model.close()
                            stack.back()
                        },
                        onChoose = { picker.launch(PickVisualMediaRequest(PickVisualMedia.VideoOnly)) },
                        onLength = app.splitter::setLength,
                        onQuality = app.splitter::setQuality,
                        onSend = ::onSend,
                        onSave = ::onSave,
                        onCancel = app.splitter::cancel,
                        frame = { uri, atMs -> app.videos.frame(uri, atMs, FRAME_PX)?.asImageBitmap() },
                    ),
                settingsActions =
                    SettingsActions(
                        onAppearance = app.settings::setAppearance,
                        onLanguage = { chooseLanguage(activity, app.settings, it) },
                        onPartSeconds = app.settings::setPartSeconds,
                        onQuality = app.settings::setQuality,
                        onSendWith = app.settings::setSendWith,
                    ),
                onLink = { link ->
                    try {
                        activity.startActivity(Intent(Intent.ACTION_VIEW, link.toUri()))
                    } catch (_: ActivityNotFoundException) {
                        tell(R.string.no_browser)
                    }
                },
            )
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
        if (asksWhichApp) {
            ChoiceDialog(
                title = stringResource(R.string.which_whatsapp),
                choices = installed.map { it to stringResource(it.label) },
                chosen = null,
                onChoose = {
                    asksWhichApp = false
                    app.settings.setSendWith(it)
                    send(it)
                },
                onClose = { asksWhichApp = false },
                about = stringResource(R.string.remembered),
            )
        }
    }
}
