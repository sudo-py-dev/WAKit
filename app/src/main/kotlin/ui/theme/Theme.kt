package com.wakit.app.ui.theme

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.wakit.app.R

enum class Appearance(
    @param:StringRes val label: Int,
) {
    SYSTEM(R.string.same_as_phone),
    LIGHT(R.string.light),
    DARK(R.string.dark),
}

private class Palette(
    val background: Color,
    val card: Color,
    val text: Color,
    val quietText: Color,
    val main: Color,
    val onMain: Color,
    val second: Color,
    val onSecond: Color,
    val border: Color,
    val line: Color,
    val error: Color,
)

private val Light =
    Palette(
        background = Color(0xFFF3F5F9),
        card = Color(0xFFFFFFFF),
        text = Color(0xFF141B2D),
        quietText = Color(0xFF56607A),
        main = Color(0xFF2747D9),
        onMain = Color(0xFFFFFFFF),
        second = Color(0xFFDCE3FF),
        onSecond = Color(0xFF14246E),
        border = Color(0xFF7C869E),
        line = Color(0xFFDDE2EC),
        error = Color(0xFFB3261E),
    )

private val Dark =
    Palette(
        background = Color(0xFF10141E),
        card = Color(0xFF1A2030),
        text = Color(0xFFE6EAF4),
        quietText = Color(0xFFA0A9BF),
        main = Color(0xFFA9B8FF),
        onMain = Color(0xFF101B4D),
        second = Color(0xFF28335F),
        onSecond = Color(0xFFDCE3FF),
        border = Color(0xFF707B95),
        line = Color(0xFF2B3346),
        error = Color(0xFFFFB4AB),
    )

private fun Palette.colors() =
    lightColorScheme(
        primary = main,
        onPrimary = onMain,
        primaryContainer = main,
        onPrimaryContainer = onMain,
        inversePrimary = onMain,
        secondary = second,
        onSecondary = onSecond,
        secondaryContainer = second,
        onSecondaryContainer = onSecond,
        tertiary = main,
        onTertiary = onMain,
        tertiaryContainer = main,
        onTertiaryContainer = onMain,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = line,
        onSurfaceVariant = quietText,
        surfaceTint = main,
        inverseSurface = text,
        inverseOnSurface = background,
        error = error,
        onError = background,
        errorContainer = error,
        onErrorContainer = background,
        outline = border,
        outlineVariant = line,
        scrim = Color.Black,
        surfaceBright = card,
        surfaceDim = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = card,
        primaryFixed = main,
        primaryFixedDim = main,
        onPrimaryFixed = onMain,
        onPrimaryFixedVariant = onMain,
        secondaryFixed = second,
        secondaryFixedDim = second,
        onSecondaryFixed = onSecond,
        onSecondaryFixedVariant = onSecond,
        tertiaryFixed = main,
        tertiaryFixedDim = main,
        onTertiaryFixed = onMain,
        onTertiaryFixedVariant = onMain,
    )

/** A blue card that stands out, the same in light and dark. */
object Blue {
    val start = Color(0xFF3657E6)
    val end = Color(0xFF1B34AE)
    val text = Color.White
}

internal fun colorsFor(dark: Boolean) = (if (dark) Dark else Light).colors()

private val AppType =
    Typography().run {
        copy(
            headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
            titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        )
    }

@Composable
fun AppTheme(
    choice: Appearance,
    content: @Composable () -> Unit,
) {
    val dark =
        when (choice) {
            Appearance.SYSTEM -> isSystemInDarkTheme()
            Appearance.LIGHT -> false
            Appearance.DARK -> true
        }
    CompositionLocalProvider(LocalIsDark provides dark) {
        MaterialTheme(colorScheme = colorsFor(dark), typography = AppType) {
            Surface(Modifier.fillMaxSize(), content = content)
        }
    }
}
