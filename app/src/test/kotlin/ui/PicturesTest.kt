package com.wakit.app.ui

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.wakit.app.R
import com.wakit.app.home.HomeScreen
import com.wakit.app.settings.AboutScreen
import com.wakit.app.settings.QualityDialog
import com.wakit.app.settings.Settings
import com.wakit.app.settings.SettingsActions
import com.wakit.app.settings.SettingsScreen
import com.wakit.app.share.WhatsApp
import com.wakit.app.split.LengthDialog
import com.wakit.app.split.Opening
import com.wakit.app.split.Problem
import com.wakit.app.split.Quality
import com.wakit.app.split.SplitActions
import com.wakit.app.split.SplitScreen
import com.wakit.app.split.SplitState
import com.wakit.app.split.Work
import com.wakit.app.split.sampleJob
import com.wakit.app.ui.theme.AppTheme
import com.wakit.app.ui.theme.Appearance
import org.junit.Rule
import org.junit.Test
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

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PicturesTest(
    private val look: Look,
) {
    @get:Rule val compose = createComposeRule()

    private val job = sampleJob()

    private fun split(
        name: String,
        state: SplitState,
        opening: Opening = Opening.Done,
        hasWhatsApp: Boolean = true,
    ) = draw(name) { SplitScreen(opening, state, hasWhatsApp, SplitActions(frame = { _, at -> sampleFrame(at) })) }

    @Test fun homeNew() = draw("home-1-new") { HomeScreen(SplitState(), {}, {}, {}) }

    @Test fun homeBusy() =
        draw(
            "home-2-busy",
        ) { HomeScreen(SplitState(job, setOf(1), Work.Making(2, 0.4f)), {}, {}, {}) }

    @Test fun splitEmpty() = split("split-1-empty", SplitState())

    @Test fun splitOpening() = split("split-2-opening", SplitState(), Opening.Now)

    @Test fun splitFailed() = split("split-3-failed", SplitState(), Opening.Failed(Problem.NOT_A_VIDEO))

    @Test fun splitReady() = split("split-4-ready", SplitState(job))

    @Test fun splitWorking() = split("split-5-working", SplitState(job, setOf(1), Work.Making(2, 0.4f)))

    @Test fun splitFull() =
        split(
            "split-6-full",
            SplitState(sampleJob(70).copy(sent = 30, saved = true), (1..70).toSet()),
        )

    @Test fun splitNoSpace() =
        split(
            "split-7-no-space",
            SplitState(job, work = Work.Stopped(Problem.NO_SPACE, 180_000_000)),
        )

    @Test fun splitNoWhatsApp() = split("split-8-no-whatsapp", SplitState(job), hasWhatsApp = false)

    @Test fun lengthDialog() = draw("dialog-1-length") { LengthDialog(75, {}, {}) }

    @Test fun qualityDialog() = draw("dialog-2-quality") { QualityDialog(Quality.P720, {}, {}) }

    @Test fun whichApp() =
        draw("dialog-3-which-app") {
            ChoiceDialog(
                stringResource(R.string.which_whatsapp),
                WhatsApp.entries.map {
                    it to stringResource(it.label)
                },
                null,
                {},
                {},
                stringResource(R.string.remembered),
            )
        }

    @Test fun settings() = draw("settings-1") { SettingsScreen(Settings(), "", SettingsActions(), {}, {}, {}) }

    @Test fun about() = draw("settings-2-about") { AboutScreen({}, {}) }

    private fun draw(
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
private fun sampleFrame(atMs: Long): ImageBitmap {
    val bitmap = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888)
    val hue = (200 + atMs / 1_000 * 0.7f) % 360
    bitmap.eraseColor(Color.HSVToColor(floatArrayOf(hue, 0.4f, 0.75f)))
    return bitmap.asImageBitmap()
}
