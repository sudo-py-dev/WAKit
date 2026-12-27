package com.wakit.app.ui

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.wakit.app.ui.theme.AppTheme
import com.wakit.app.ui.theme.Appearance
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File

enum class Look(
    val phone: String,
    val dark: Boolean = false,
    val text: Float = 1f,
) {
    LIGHT("en-w411dp-h891dp-xhdpi"),
    SMALL_BIG_TEXT("iw-ldrtl-w320dp-h568dp-xhdpi", dark = true, text = 2f),
    DARK("en-w411dp-h891dp-xhdpi", dark = true),
    HEBREW("iw-ldrtl-w411dp-h891dp-xhdpi"),
    SMALL("en-w320dp-h568dp-xhdpi"),
    SIDEWAYS("en-w891dp-h411dp-land-xhdpi"),
    TABLET("en-w800dp-h1280dp-hdpi"),
    BIG_TEXT("en-w411dp-h891dp-xhdpi", text = 2f),
}

/** Draws a screen in every look to `build/pictures`. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class Pictures(
    private val look: Look,
) {
    @get:Rule val compose = createComposeRule()

    protected fun draw(
        name: String,
        screen: @Composable () -> Unit,
    ) {
        RuntimeEnvironment.setQualifiers(look.phone)
        RuntimeEnvironment.setFontScale(look.text)
        compose.mainClock.autoAdvance = false // why: a cursor never stops, and the test would wait for it
        val theme = if (look.dark) Appearance.DARK else Appearance.LIGHT
        compose.setContent { AppTheme(theme) { screen() } }
        compose.mainClock.advanceTimeBy(1_000) // opening animations are over
        val hasDialog = compose.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty() // a sheet is one too
        val drawn = if (hasDialog) compose.onNode(isDialog()) else compose.onRoot()
        val picture = drawn.captureToImage().asAndroidBitmap()
        val file = File(System.getProperty("pictures"), "${look.name}/$name.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    companion object {
        private val asked =
            System
                .getProperty("looks")
                .orEmpty()
                .split(",")
                .filter { it.isNotEmpty() }

        @JvmStatic
        @Parameters(name = "{0}")
        fun looks() = Look.entries.filter { asked.isEmpty() || it.name in asked }
    }
}

/** A made-up picture, so the parts do not look alike. */
fun sampleFrame(atMs: Long): ImageBitmap {
    val bitmap = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888)
    val hue = (200 + atMs / 1_000 * 0.7f) % 360
    bitmap.eraseColor(Color.HSVToColor(floatArrayOf(hue, 0.4f, 0.75f)))
    return bitmap.asImageBitmap()
}
