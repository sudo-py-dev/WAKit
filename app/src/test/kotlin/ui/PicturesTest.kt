package com.wakit.app.ui

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import com.wakit.app.R
import com.wakit.app.clean.sampleFiles
import com.wakit.app.home.HomeActions
import com.wakit.app.home.HomeScreen
import com.wakit.app.home.HomeState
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
import com.wakit.app.split.VideoSize
import com.wakit.app.split.Work
import com.wakit.app.split.sampleJob
import com.wakit.app.status.sampleStatuses
import org.junit.Test
import org.robolectric.RuntimeEnvironment

class PicturesTest(
    look: Look,
) : Pictures(look) {
    private val job = sampleJob()
    private val all = job.parts.map { it.number }.toSet()
    private val homeActions =
        HomeActions(
            split =
                SplitActions(frame = {
                    _,
                    part,
                    ->
                    sampleFrame(part.startMs)
                }),
            picture = { sampleFrame(it.changed) },
        )

    private fun split(
        name: String,
        state: SplitState,
        opening: Opening = Opening.Done,
        hasWhatsApp: Boolean = true,
    ) = draw(name) {
        SplitScreen(
            opening,
            state,
            hasWhatsApp,
            SplitActions(frame = {
                _,
                part,
                ->
                sampleFrame(part.startMs)
            }),
        )
    }

    @Test fun homeNew() = draw("home-1-new") { HomeScreen(HomeState(), homeActions) }

    @Test fun homeBusy() =
        draw(
            "home-2-busy",
        ) { HomeScreen(HomeState(SplitState(job, setOf(1), Work.Making(2, 0.4f)), sampleStatuses(5)), homeActions) }

    @Test fun homeReady() =
        draw("home-3-ready") {
            val last = SplitState(job.copy(sent = 4), all)
            HomeScreen(HomeState(last, sampleStatuses(14), sampleFiles()), homeActions)
        }

    @Test fun homeFresh() =
        draw("home-4-fresh") {
            HomeScreen(HomeState(SplitState(job, all), sampleStatuses(14), sampleFiles()), homeActions)
        }

    /** From one video to a hand of cards. */
    @Test fun homeMoves() {
        var last by mutableStateOf(SplitState(job.copy(id = "0", sent = 4), all)) // why: the work goes on
        draw("home-5-0") { HomeScreen(HomeState(last, sampleStatuses(14), sampleFiles()), homeActions) }

        fun shows(
            name: String,
            state: SplitState,
            afterMs: Long,
        ) {
            compose.runOnUiThread { last = state }
            compose.mainClock.advanceTimeBy(afterMs)
            save("home-5-$name")
        }
        shows("1-cut", SplitState(job, work = Work.Making(1, 0.1f)), 450)
        shows("2-apart", SplitState(job, work = Work.Making(1, 0.6f)), 650)
        shows("3-fills", SplitState(job, setOf(1, 2), Work.Making(3, 0.4f)), 900)
        shows("4-cards", SplitState(job, all), 260)
        shows("5-hand", SplitState(job, all), 2_500)
        shows("6-whole", SplitState(job.copy(sent = 4), all), 2_500)
    }

    @Test fun splitEmpty() = split("split-1-empty", SplitState())

    @Test fun splitOpening() = split("split-2-opening", SplitState(), Opening.Now)

    @Test fun splitFailed() = split("split-3-failed", SplitState(), Opening.Failed(Problem.NOT_A_VIDEO))

    @Test fun splitReady() = split("split-4-ready", SplitState(job))

    @Test fun splitStanding() {
        val standing = job.copy(video = job.video.copy(durationMs = 115_000, size = VideoSize(1080, 1920)))
        split("split-9-standing", SplitState(standing, setOf(1, 2)))
    }

    @Test fun splitOnlyParts() =
        split("split-13-only-parts", SplitState(job, job.parts.map { it.number }.toSet(), hasVideo = false))

    @Test fun splitLost() = split("split-14-lost", SplitState(job, setOf(1), hasVideo = false))

    @Test fun splitWorking() = split("split-5-working", SplitState(job, setOf(1), Work.Making(2, 0.4f)))

    @Test fun swiping() {
        split("split-10-deck", SplitState(job))
        val phone = RuntimeEnvironment.getApplication().resources
        val way = if (phone.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) 1 else -1
        val first = compose.onNodeWithContentDescription(phone.getString(R.string.part_name, 1, "01:00"))
        first.performTouchInput {
            down(center)
            repeat(5) { moveBy(Offset(way * width / 14f, 0f)) }
        }
        save("split-11-deck-swiped")
        first.performTouchInput { up() }
        listOf(100L, 900L).forEach {
            compose.mainClock.advanceTimeBy(it)
            save("split-12-deck-$it")
        }
    }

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

    @Test fun settings() =
        draw(
            "settings-1",
        ) { SettingsScreen(Settings(), "", SettingsActions(onWidget = {}), {}, {}, {}) }

    @Test fun about() = draw("settings-2-about") { AboutScreen({}, {}) }
}
