package com.wakit.app.ui

import androidx.compose.material3.contentColorFor
import com.wakit.app.ui.theme.colorsFor
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeTest {
    @Test
    fun `text on a card has the normal text color, not the one for errors`() {
        listOf(true, false).forEach { dark ->
            val colors = colorsFor(dark)
            assertEquals(colors.onSurface, colors.contentColorFor(colors.surfaceContainer))
        }
    }
}
