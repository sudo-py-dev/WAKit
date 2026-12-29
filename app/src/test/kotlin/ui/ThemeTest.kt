package com.wakit.app.ui

import androidx.compose.material3.contentColorFor
import androidx.compose.ui.graphics.luminance
import com.wakit.app.ui.theme.Stage
import com.wakit.app.ui.theme.colorsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    @Test
    fun `text on a card has the normal text color, not the one for errors`() {
        listOf(true, false).forEach { dark ->
            val colors = colorsFor(dark)
            assertEquals(colors.onSurface, colors.contentColorFor(colors.surfaceContainer))
        }
    }

    @Test
    fun `all words are clear on what is behind them, in light and dark`() {
        listOf(true, false).map(::colorsFor).forEach { colors ->
            colors
                .run {
                    listOf(
                        onSurface to surface,
                        onSurface to surfaceContainer,
                        onSurface to surfaceVariant,
                        onSurfaceVariant to surface,
                        onSurfaceVariant to surfaceContainer,
                        onPrimary to primary,
                        onSecondaryContainer to secondaryContainer,
                        error to surface,
                        Stage.text to Stage.glow,
                        Stage.onMain to Stage.main,
                    )
                }.forEach { (word, back) ->
                    val (dark, light) = listOf(word, back).map { it.luminance() + 0.05f }.sorted()
                    assertTrue("$word on $back: ${light / dark}", light / dark >= 4.5f)
                }
        }
    }
}
