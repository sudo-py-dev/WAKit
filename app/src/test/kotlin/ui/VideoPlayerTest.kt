package com.wakit.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import com.wakit.app.R
import com.wakit.app.settings.Appearance
import com.wakit.app.ui.theme.AppTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VideoPlayerTest {
    @get:Rule val screen = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the video is in the app's own window, not in a dialog`() {
        screen.setContent { AppTheme(Appearance.SYSTEM) { VideoPlayer("file:///none.mp4", {}, {}) } }
        screen.onAllNodes(isDialog()).assertCountEquals(0)
    }

    @Test
    fun `the buttons stay above Android's bar`() {
        screen.setContent { AppTheme(Appearance.SYSTEM) { PlayerButtons(true, 0, 60_000, {}, {}, {}) } }
        val bar = 100
        screen.runOnUiThread {
            val insets =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(Type.navigationBars(), Insets.of(0, 0, 0, bar))
                    .setInsetsIgnoringVisibility(Type.navigationBars(), Insets.of(0, 0, 0, bar))
                    .build()
            ViewCompat.dispatchApplyWindowInsets(screen.activity.window.decorView, insets)
        }
        val pause = screen.onNodeWithContentDescription(screen.activity.getString(R.string.pause)).assertIsDisplayed()
        val end = screen.onRoot().getUnclippedBoundsInRoot().bottom
        val room = with(screen.density) { bar.toDp() }
        assertTrue(pause.getUnclippedBoundsInRoot().bottom <= end - room + 1.dp)
    }
}
