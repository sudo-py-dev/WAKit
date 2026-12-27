package com.wakit.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.wakit.app.ui.theme.AppTheme
import com.wakit.app.ui.theme.Appearance
import com.wakit.app.ui.theme.Tone
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ToneTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `every sign is clear on its color, in light and dark`() {
        val pairs = mutableMapOf<String, Pair<Color, Color>>()
        compose.setContent {
            listOf(Appearance.LIGHT, Appearance.DARK).forEach { look ->
                AppTheme(look) { Tone.entries.forEach { pairs["$look $it"] = it.soft to it.strong } }
            }
        }
        compose.waitForIdle()
        pairs.forEach { (name, colors) ->
            val (dark, light) = colors.toList().map { it.luminance() + 0.05f }.sorted()
            assertTrue("$name: ${light / dark}", light / dark >= 4.5f)
        }
    }
}
