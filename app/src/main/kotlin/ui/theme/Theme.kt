package com.wakit.app.ui.theme

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
        background = Color(0xFFFAF9F6),
        card = Color(0xFFFFFFFF),
        text = Color(0xFF17161A),
        quietText = Color(0xFF605D66),
        main = Color(0xFF17161A),
        onMain = Color(0xFFFFFFFF),
        second = Color(0xFFFFE7B0),
        onSecond = Color(0xFF3D2A00),
        border = Color(0xFF85818C),
        line = Color(0xFFE8E5DE),
        error = Color(0xFFB3261E),
    )

private val Dark =
    Palette(
        background = Color(0xFF0E0E10),
        card = Color(0xFF1D1C20),
        text = Color(0xFFF1EFEA),
        quietText = Color(0xFFABA7B0),
        main = Color(0xFFFFC95C),
        onMain = Color(0xFF2B1D00),
        second = Color(0xFF3B3120),
        onSecond = Color(0xFFFFE7B0),
        border = Color(0xFF7B7782),
        line = Color(0xFF2E2C32),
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

/** Where a video, a photo or a result stands. The same in light and dark, so the picture is the color. */
object Stage {
    val back = Color(0xFF17161A)
    val glow = Color(0xFF34313B)
    val text = Color.White
    val main = Color(0xFFFFC95C)
    val onMain = Color(0xFF2B1D00)

    /** The main button while it works: how much is done, on what is left. White words are clear on both. */
    val left = Color(0xFF3B3120)
    val made = Color(0xFF7A5C1E)

    /** Over what is not cut yet. */
    val shade = Color(0x9E0C0C10)

    /** Behind words on a picture, at its top and at its foot. They are as high as the words, so any size is clear. */
    val head = Brush.verticalGradient(listOf(Color(0xB3000000), Color(0x66000000), Color.Transparent))
    val foot = Brush.verticalGradient(0f to Color.Transparent, 0.25f to Color(0x99000000), 1f to Color(0xD9000000))
}

internal fun colorsFor(dark: Boolean) = (if (dark) Dark else Light).colors()

private val AppType =
    Typography().run {
        copy(
            headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
            titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
            titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
            displayMedium = displayMedium.copy(fontWeight = FontWeight.Bold),
            displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold),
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
            ClockFor(dark)
            Surface(Modifier.fillMaxSize(), content = content)
        }
    }
}

/** The colors of the dark theme for what stands on a picture or on black, also when the app is light. */
@Composable
fun StageColors(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalIsDark provides true) {
        MaterialTheme(colorScheme = colorsFor(dark = true), typography = AppType) {
            CompositionLocalProvider(LocalContentColor provides Stage.text, content = content)
        }
    }

/** Black around one picture on the whole screen. */
@Composable
fun OnStage(content: @Composable () -> Unit) =
    StageColors {
        WhiteClock()
        Surface(Modifier.fillMaxSize(), content = content)
    }
