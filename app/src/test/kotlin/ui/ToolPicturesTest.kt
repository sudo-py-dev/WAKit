package com.wakit.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import com.wakit.app.chat.ChatScreen
import com.wakit.app.chat.CountryDialog
import com.wakit.app.chat.countries
import com.wakit.app.clean.BinFile
import com.wakit.app.clean.BinScreen
import com.wakit.app.clean.CleanActions
import com.wakit.app.clean.CleanScreen
import com.wakit.app.clean.CleanState
import com.wakit.app.clean.FilePreview
import com.wakit.app.clean.FilesScreen
import com.wakit.app.clean.Junk
import com.wakit.app.clean.JunkScreen
import com.wakit.app.clean.Kind
import com.wakit.app.clean.Shelf
import com.wakit.app.clean.sampleFiles
import com.wakit.app.crash.CrashScreen
import com.wakit.app.crash.crashReport
import com.wakit.app.fit.Back
import com.wakit.app.fit.FitActions
import com.wakit.app.fit.FitScreen
import com.wakit.app.fit.FitStage
import com.wakit.app.fit.FitState
import com.wakit.app.fit.drawPage
import com.wakit.app.fit.samplePhoto
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.status.StatusActions
import com.wakit.app.status.StatusScreen
import com.wakit.app.status.StatusState
import com.wakit.app.status.StatusViewer
import com.wakit.app.status.sampleStatuses
import com.wakit.app.ui.theme.OnPicture
import com.wakit.app.ui.theme.OnStage
import com.wakit.app.work.Steps
import org.junit.Test
import java.util.Locale

class ToolPicturesTest(
    look: Look,
) : Pictures(look) {
    private val both = WhatsApp.entries
    private val statuses = sampleStatuses(14)
    private val ready = StatusState(WhatsApp.REGULAR, Stage.READY, new = statuses)
    private val statusActions = StatusActions(picture = { it, _ -> sampleFrame(it.changed) })

    private val files = sampleFiles()
    private val cleaning =
        CleanState(
            app = WhatsApp.REGULAR,
            stage = Stage.READY,
            files = files,
            copies = listOf(files.take(3), files.drop(5).take(2)),
            bin = files.takeLast(4).map { BinFile(it, System.currentTimeMillis() - 100_000_000) },
        )
    private val cleanActions = CleanActions(picture = { file, _ -> sampleFrame(file.size / 100) })

    private fun status(
        name: String,
        state: StatusState,
    ) = draw(name) { StatusScreen(state, both, statusActions) }

    @Test fun noFolder() = status("status-1-no-folder", StatusState(WhatsApp.REGULAR, Stage.NO_FOLDER))

    @Test fun noStatuses() = status("status-2-none", ready.copy(new = emptyList()))

    @Test fun statusesFull() = status("status-3-full", ready)

    @Test fun statusesChosen() =
        status(
            "status-4-chosen",
            ready.copy(chosen = statuses.take(3).map { it.link }.toSet()),
        )

    @Test fun savingMany() {
        val chosen = statuses.take(3).map { it.link }.toSet()
        status("status-9-saving", ready.copy(chosen = chosen, saving = Steps(1, 3)))
    }

    @Test fun noneSaved() = status("status-5-none-saved", ready.copy(showsSaved = true))

    @Test fun oneStatus() =
        draw(
            "status-6-one",
        ) { OnStage { StatusViewer(statuses, statuses[1].link, false, statusActions, {}) {} } }

    @Test fun oneSaved() =
        draw("status-7-one-saved") {
            OnStage { StatusViewer(statuses, statuses[2].link, false, statusActions, {}) {} }
        }

    @Test fun cleanUp() = draw("clean-1") { CleanScreen(cleaning, both, cleanActions) }

    @Test fun comparing() = draw("clean-2-comparing") { CleanScreen(cleaning.copy(copies = null), both, cleanActions) }

    @Test fun counting() =
        draw("clean-3-counting") { CleanScreen(cleaning.copy(copies = null, isCounting = true), both, cleanActions) }

    private val junk =
        files.filter { it.kind == Kind.PHOTOS }.let { photos ->
            val stickers = photos.take(3).map { it.copy(id = "s${it.id}", path = "WhatsApp Stickers/${it.name}") }
            cleaning.copy(
                files = files + stickers,
                junk = photos.mapIndexed { i, it -> it.id to listOf(Junk.CARDS, Junk.SCREENSHOTS)[i % 2] }.toMap(),
                before = Long.MAX_VALUE,
            )
        }

    @Test fun oldJunk() = draw("clean-4-junk") { JunkScreen(junk, cleanActions, {}) {} }

    @Test fun lookingForJunk() =
        draw("clean-5-looking") { JunkScreen(junk.copy(search = Steps(120, 940)), cleanActions, {}) {} }

    @Test fun lookStopped() =
        draw(
            "clean-6-stopped",
        ) { JunkScreen(junk.copy(isSearchStopped = true), cleanActions, {}) {} }

    @Test fun oldAds() = shelf("files-7-ads", Shelf.OLD_CARDS, junk)

    @Test fun oldStickers() = shelf("files-8-stickers", Shelf.OLD_STICKERS, junk)

    @Test fun previewOfADocument() =
        draw(
            "clean-9-preview-document",
        ) { FilePreview(files.first { it.kind == Kind.DOCUMENTS }, cleanActions) {} }

    @Test fun previewOfAPhoto() =
        draw(
            "clean-10-preview-photo",
        ) { FilePreview(files.first { it.kind == Kind.PHOTOS }, cleanActions) {} }

    @Test fun crash() =
        draw(
            "crash-1",
        ) { CrashScreen(crashReport(IllegalStateException(), "STATUS"), {}, {}, { true }) }

    @Test fun videoButtons() =
        draw("status-8-playing") {
            Box(Modifier.background(OnPicture.screen)) { PlayerButtons(false, 83_000, 210_000, {}, {}, {}) }
        }

    private fun shelf(
        name: String,
        shelf: Shelf,
        state: CleanState = cleaning,
    ) = draw(name) { FilesScreen(shelf, state, cleanActions) {} }

    @Test fun biggest() = shelf("files-1-biggest", Shelf.BIGGEST)

    @Test fun chosen() =
        shelf(
            "files-2-chosen",
            Shelf.BIGGEST,
            cleaning.copy(chosen = files.take(5).map { it.id }.toSet()),
        )

    @Test fun copies() = shelf("files-3-copies", Shelf.COPIES)

    @Test fun moving() = shelf("files-4-moving", Shelf.BIGGEST, cleaning.copy(moving = Steps(12, 40)))

    @Test fun noFiles() = shelf("files-5-none", Shelf.VOICE, CleanState(WhatsApp.REGULAR, Stage.READY))

    @Test fun videos() = shelf("files-6-videos", Shelf.VIDEOS)

    @Test fun bin() = draw("bin-1") { BinScreen(cleaning, cleanActions) {} }

    @Test fun binChosen() =
        draw("bin-4-chosen") {
            BinScreen(
                cleaning.copy(
                    chosen =
                        cleaning.bin
                            .take(2)
                            .map { it.file.id }
                            .toSet(),
                ),
                cleanActions,
            ) {}
        }

    @Test fun emptying() =
        draw("bin-3-emptying") {
            BinScreen(cleaning.copy(moving = Steps(1, 4), isDeleting = true), cleanActions) {}
        }

    @Test fun binEmpty() = draw("bin-2-empty") { BinScreen(CleanState(WhatsApp.REGULAR), cleanActions) {} }

    private fun fit(
        name: String,
        state: FitState,
    ) = draw(name) { FitScreen(state, true, FitActions()) }

    @Test fun fitReady() {
        val page = drawPage(samplePhoto(400, 300), Back.BLUR).asImageBitmap()
        fit("fit-1-blurred", FitState(FitStage.READY, page = page))
    }

    @Test fun fitColor() {
        val page = drawPage(samplePhoto(300, 400), Back.OWN_COLOR).asImageBitmap()
        fit("fit-2-color", FitState(FitStage.READY, Back.OWN_COLOR, page))
    }

    @Test fun fitEmpty() = fit("fit-3-empty", FitState())

    @Test fun fitBroken() = fit("fit-4-broken", FitState(FitStage.FAILED))

    @Test fun chat() = draw("chat-1") { ChatScreen("IL", {}) { _, _ -> } }

    @Test fun countryDialog() = draw("dialog-5-country") { CountryDialog(countries(Locale.ENGLISH), {}, {}) }

    @Test fun emptyDialog() =
        draw("dialog-4-empty-bin") {
            DeleteDialog("Delete 7 files forever?", "This cannot be undone.", {}, {})
        }
}
