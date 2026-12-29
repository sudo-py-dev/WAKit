package com.wakit.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val LocalIsDark = staticCompositionLocalOf { false }

/** A soft color and a strong one, so a tool or a kind of file is found with one look. Never the only sign. */
enum class Tone(
    private val softLight: Long,
    private val strongLight: Long,
    private val softDark: Long,
    private val strongDark: Long,
) {
    PLAIN(0xFFECE9E2, 0xFF45424B, 0xFF2E2C32, 0xFFD9D5DF),
    BLUE(0xFFDCE3FF, 0xFF2747D9, 0xFF28335F, 0xFFA9B8FF),
    VIOLET(0xFFECDFFF, 0xFF6B3FC4, 0xFF3B2C5E, 0xFFCDB5FF),
    AMBER(0xFFFFEBC2, 0xFF8A5A00, 0xFF4A3714, 0xFFFFC95C),
    TEAL(0xFFCDF1EA, 0xFF00695F, 0xFF123F3B, 0xFF7FDCCB),
    ROSE(0xFFFFDCE4, 0xFFB3264E, 0xFF552432, 0xFFFFB1C4),
    ;

    val soft @Composable get() = Color(if (LocalIsDark.current) softDark else softLight)
    val strong @Composable get() = Color(if (LocalIsDark.current) strongDark else strongLight)
}

/** For signs on a photo or a video. The same in light and dark, because the picture is the same too. */
object OnPicture {
    val back = Color.Black.copy(alpha = 0.6f)
    val sign = Color.White
    val line = Color.White.copy(alpha = 0.35f)

    /** Around a video on the whole screen. */
    val screen = Color.Black
}
