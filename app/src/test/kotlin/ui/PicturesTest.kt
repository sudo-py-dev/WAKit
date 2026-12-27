package com.wakit.app.ui

import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.home.HomeActions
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
import com.wakit.app.split.VideoSize
import com.wakit.app.split.Work
import com.wakit.app.split.sampleJob
import org.junit.Test

class PicturesTest(
    look: Look,
) : Pictures(look) {
    private val job = sampleJob()

    private fun split(
        name: String,
        state: SplitState,
        opening: Opening = Opening.Done,
        hasWhatsApp: Boolean = true,
    ) = draw(name) { SplitScreen(opening, state, hasWhatsApp, SplitActions(frame = { _, at -> sampleFrame(at) })) }

    @Test fun homeNew() = draw("home-1-new") { HomeScreen(SplitState(), HomeActions()) }

    @Test fun homeBusy() =
        draw(
            "home-2-busy",
        ) { HomeScreen(SplitState(job, setOf(1), Work.Making(2, 0.4f)), HomeActions()) }

    @Test fun homeReady() =
        draw("home-3-ready") { HomeScreen(SplitState(job, job.parts.map { it.number }.toSet()), HomeActions()) }

    @Test fun splitEmpty() = split("split-1-empty", SplitState())

    @Test fun splitOpening() = split("split-2-opening", SplitState(), Opening.Now)

    @Test fun splitFailed() = split("split-3-failed", SplitState(), Opening.Failed(Problem.NOT_A_VIDEO))

    @Test fun splitReady() = split("split-4-ready", SplitState(job))

    @Test fun splitStanding() {
        val standing = job.copy(video = job.video.copy(durationMs = 115_000, size = VideoSize(1080, 1920)))
        split("split-9-standing", SplitState(standing, setOf(1, 2)))
    }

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
}
