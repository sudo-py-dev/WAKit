package com.wakit.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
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

/** A phone with a clock at the top and three buttons at the bottom. */
private val PHONE_BARS =
    WindowInsetsCompat
        .Builder()
        .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, 48, 0, 96))
        .build()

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
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(PHONE_BARS)) {
                AppTheme(theme) { screen() }
            }
        }
        compose.mainClock.advanceTimeBy(1_000) // opening animations are over
        save(name)
    }

    /** What is on the screen now, also in the middle of a motion. */
    protected fun save(name: String) {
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

/** A made-up photo: sky, sun and hills, another one for each moment, so the parts do not look alike. */
fun sampleFrame(atMs: Long): ImageBitmap {
    val bitmap = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
    val hue = (200 + atMs / 1_000 * 0.7f) % 360

    fun color(
        strong: Float,
        light: Float,
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.HSVToColor(floatArrayOf(hue, strong, light)) }
    bitmap.eraseColor(color(0.35f, 0.95f).color)
    Canvas(bitmap).run {
        val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 240, 200) }
        drawCircle(90f + atMs / 1_000 % 140, 110f, 26f, sun)
        drawCircle(250f, 330f, 150f, color(0.45f, 0.65f))
        drawCircle(70f, 380f, 190f, color(0.55f, 0.45f))
    }
    return bitmap.asImageBitmap()
}
