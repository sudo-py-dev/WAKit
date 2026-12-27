package com.wakit.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import com.wakit.app.home.HomeScreen
import com.wakit.app.settings.AboutScreen
import com.wakit.app.settings.REPOSITORY
import com.wakit.app.settings.Settings
import com.wakit.app.settings.SettingsActions
import com.wakit.app.settings.SettingsScreen
import com.wakit.app.split.Opening
import com.wakit.app.split.SplitActions
import com.wakit.app.split.SplitScreen
import com.wakit.app.split.SplitState

enum class Screen { HOME, SPLIT, SETTINGS, ABOUT }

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
    val hasWhatsApp: Boolean = true,
)

@Composable
fun AppScreens(
    stack: ScreenStack,
    shown: Shown,
    splitActions: SplitActions,
    settingsActions: SettingsActions,
    onLink: (String) -> Unit,
) {
    BackHandler(enabled = stack.canGoBack) { if (stack.top == Screen.SPLIT) splitActions.onBack() else stack.back() }
    when (stack.top) {
        Screen.HOME ->
            HomeScreen(
                last = shown.split,
                onSplit = splitActions.onChoose,
                onLast = { stack.open(Screen.SPLIT) },
                onSettings = { stack.open(Screen.SETTINGS) },
            )
        Screen.SPLIT -> SplitScreen(shown.opening, shown.split, shown.hasWhatsApp, splitActions)
        Screen.SETTINGS ->
            SettingsScreen(
                settings = shown.settings,
                language = shown.language,
                actions = settingsActions,
                onBack = stack::back,
                onFeedback = { onLink("$REPOSITORY/issues/new/choose") },
                onAbout = { stack.open(Screen.ABOUT) },
            )
        Screen.ABOUT -> AboutScreen(stack::back, onLink)
    }
}
