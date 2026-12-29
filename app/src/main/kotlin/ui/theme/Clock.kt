package com.wakit.app.ui.theme

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

private val Activity.bars get() = WindowCompat.getInsetsController(window, window.decorView)

/** The clock and Android's signs can be read on the app's own theme, also when the phone has the other one. */
@Composable
internal fun ClockFor(dark: Boolean) {
    val activity = LocalActivity.current ?: return
    DisposableEffect(activity, dark) {
        activity.bars.isAppearanceLightStatusBars = !dark
        activity.bars.isAppearanceLightNavigationBars = !dark
        onDispose {}
    }
}

/** White, while something dark lies under the clock. */
@Composable
fun WhiteClock() {
    val activity = LocalActivity.current ?: return
    val isDark = LocalIsDark.current
    DisposableEffect(activity, isDark) {
        val before = activity.bars.isAppearanceLightStatusBars
        activity.bars.isAppearanceLightStatusBars = false
        onDispose { activity.bars.isAppearanceLightStatusBars = before }
    }
}
