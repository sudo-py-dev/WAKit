package com.wakit.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import com.wakit.app.clean.CleanActions
import com.wakit.app.clean.CleanScreen
import com.wakit.app.clean.CleanState
import com.wakit.app.home.HomeActions
import com.wakit.app.home.HomeScreen
import com.wakit.app.home.HomeState
import com.wakit.app.settings.AboutScreen
import com.wakit.app.settings.REPOSITORY
import com.wakit.app.settings.Settings
import com.wakit.app.settings.SettingsActions
import com.wakit.app.settings.SettingsScreen
import com.wakit.app.share.WhatsApp
import com.wakit.app.split.Opening
import com.wakit.app.split.SplitActions
import com.wakit.app.split.SplitScreen
import com.wakit.app.split.SplitState
import com.wakit.app.status.StatusActions
import com.wakit.app.status.StatusScreen
import com.wakit.app.status.StatusState
import com.wakit.app.ui.theme.Motion

enum class Screen { HOME, SPLIT, STATUS, CLEAN, CHAT, FIT, STICKERS, EXTRA, SETTINGS, ABOUT }

/** The screens on top of each other. Back takes the last one away, and it stays after rotation. */
class ScreenStack(
    private val screens: SnapshotStateList<Screen>,
) {
    val top get() = screens.last()
    val canGoBack get() = screens.size > 1

    /** Pressing twice opens a screen once. */
    fun open(screen: Screen) {
        if (screen in screens) while (top != screen) screens.removeAt(screens.lastIndex) else screens += screen
    }

    fun back() {
        if (canGoBack) screens.removeAt(screens.lastIndex)
    }

    companion object {
        fun startingWith(screen: Screen) = ScreenStack(listOf(Screen.HOME, screen).distinct().toMutableStateList())

        val Saver =
            listSaver<ScreenStack, String>(
                { stack -> stack.screens.map { it.name } },
                { names -> ScreenStack(names.map(Screen::valueOf).toMutableStateList()) },
            )
    }
}

/** Everything that the screens show now. */
class Shown(
    val opening: Opening = Opening.Done,
    val split: SplitState = SplitState(),
    val settings: Settings = Settings(),
    val language: String = "",
    val installed: List<WhatsApp> = emptyList(),
    val status: StatusState = StatusState(WhatsApp.REGULAR),
    val clean: CleanState = CleanState(WhatsApp.REGULAR),
)

@Composable
fun AppScreens(
    stack: ScreenStack,
    shown: Shown,
    splitActions: SplitActions,
    statusActions: StatusActions,
    cleanActions: CleanActions,
    settingsActions: SettingsActions,
    smallTool: @Composable (Screen) -> Unit,
    onLink: (String) -> Unit,
) {
    BackHandler(enabled = stack.canGoBack) { if (stack.top == Screen.SPLIT) splitActions.onBack() else stack.back() }
    AnimatedContent(stack.top, transitionSpec = { softly }, label = "screen") { screen ->
        when (screen) {
            Screen.HOME -> {
                val state =
                    HomeState(
                        shown.split.takeUnless { it.isLost } ?: SplitState(),
                        shown.status.new,
                        shown.clean.files,
                        shown.installed.isNotEmpty(),
                        shown.opening == Opening.Now,
                    )
                HomeScreen(
                    state,
                    HomeActions(
                        onSplit = splitActions.onChoose,
                        onLast = { stack.open(Screen.SPLIT) },
                        onOpen = stack::open,
                        split = splitActions,
                        picture = { statusActions.picture(it, false) },
                    ),
                )
                UpdateNotice(onLink)
            }
            Screen.SPLIT -> SplitScreen(shown.opening, shown.split, shown.installed.isNotEmpty(), splitActions)
            Screen.STATUS -> StatusScreen(shown.status, shown.installed, statusActions)
            Screen.CLEAN -> CleanScreen(shown.clean, shown.installed, cleanActions)
            Screen.CHAT, Screen.FIT, Screen.STICKERS, Screen.EXTRA -> smallTool(screen)
            Screen.SETTINGS ->
                SettingsScreen(
                    settings = shown.settings,
                    language = shown.language,
                    actions = settingsActions,
                    onBack = stack::back,
                    onFeedback = { onLink("$REPOSITORY/issues/new/choose") },
                    onAbout = { stack.open(Screen.ABOUT) },
                ) {
                    ExtraSettings()
                    UpdateSettings(onLink)
                }
            Screen.ABOUT -> AboutScreen(stack::back, onLink)
        }
    }
}

private const val FROM = 0.96f

/** The new screen comes a little closer while the old one goes. Leaving is faster than coming. */
private val softly =
    fadeIn(tween(Motion.SCREEN_MS)) + scaleIn(tween(Motion.SCREEN_MS), FROM) togetherWith
        fadeOut(tween(Motion.SMALL_MS))
