package com.wakit.app

import android.content.Intent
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
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wakit.app.crash.Place
import com.wakit.app.settings.SettingsActions
import com.wakit.app.settings.chooseLanguage
import com.wakit.app.settings.chosenLanguage
import com.wakit.app.share.installedWhatsApps
import com.wakit.app.ui.rememberFeel
import com.wakit.app.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** Connects the screens with Android. Each tool has a file of its own for that. */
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

    val askToNotify = rememberAskToNotify(activity)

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
    SideEffect { Place.screen = stack.top.name }
    AppTheme(settings.appearance) {
        Box(Modifier.fillMaxSize()) {
            AppScreens(
                stack = stack,
                shown = Shown(opening, split, settings, chosenLanguage(activity, settings), installed, status, clean),
                splitActions = splitActions(app, model, activity, stack, say, askToNotify),
                statusActions = statusActions(app, models.status, status, activity, stack, say),
                cleanActions =
                    cleanActions(app, models.clean, clean, activity, stack, say, askToNotify = askToNotify),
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
