package com.wakit.app.status

import com.wakit.app.MainThread
import com.wakit.app.folder.DiskTree
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.work.Tally
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class StatusViewModelTest {
    @get:Rule val temporary = TemporaryFolder()

    @get:Rule val main = MainThread()

    private val tree by lazy { DiskTree(temporary.root) }
    private val gallery = mutableListOf<Status>()

    private var onSave = {} // why: a test can press Stop in the middle

    private val source =
        object : StatusSource {
            override fun find(app: WhatsApp) =
                if (app ==
                    WhatsApp.REGULAR
                ) {
                    FoundStatuses(tree.statuses(gallery.map { it.name }.toSet()), gallery)
                } else {
                    null
                }

            override fun save(
                app: WhatsApp,
                status: Status,
            ) {
                if (!tree.has(".Statuses/${status.name}")) throw IOException("gone")
                onSave()
                gallery += status.copy(link = "gallery/${status.name}", isSaved = true)
            }
        }

    private fun model() = StatusViewModel(source, WhatsApp.REGULAR, main.thread).apply { look() }

    private fun fill() {
        tree.write(".Statuses/old.jpg", changed = 1_000)
        tree.write(".Statuses/video.MP4", changed = 2_000)
        tree.write(".Statuses/new.jpg", changed = 3_000)
        tree.write(".Statuses/.nomedia")
    }

    @Test
    fun `new statuses, the newest first, and only photos or videos`() =
        runTest(main.thread) {
            fill()
            val model = model()
            advanceUntilIdle()
            assertEquals(
                listOf("new.jpg", "video.MP4", "old.jpg"),
                model.state.value.shown
                    .map { it.name },
            )
            model.show(Filter.VIDEOS)
            assertEquals(
                listOf("video.MP4"),
                model.state.value.shown
                    .map { it.name },
            )
        }

    @Test
    fun `saving many marks them, and one that expired meanwhile is counted`() =
        runTest(main.thread) {
            fill()
            val model = model()
            advanceUntilIdle()
            model.chooseAll()
            tree.delete("${tree.root}/.Statuses/old.jpg")
            model.saveChosen()
            model.saveChosen() // a second tap does nothing
            advanceUntilIdle()
            val state = model.state.value
            assertEquals(Tally(2, 1), state.result)
            assertEquals(listOf(true, true), state.new.map { it.isSaved })
            assertEquals(2, state.saved.size)
            assertEquals(emptySet<String>(), state.chosen)
        }

    @Test
    fun `an expired status leaves New, and the choice too`() =
        runTest(main.thread) {
            fill()
            val model = model()
            advanceUntilIdle()
            model.chooseAll()
            tree.delete("${tree.root}/.Statuses/old.jpg")
            model.look()
            advanceUntilIdle()
            assertEquals(2, model.state.value.new.size)
            assertEquals(2, model.state.value.chosen.size)
        }

    @Test
    fun `no access shows the button, and no statuses yet is not an error`() =
        runTest(main.thread) {
            val model = model()
            advanceUntilIdle()
            assertEquals(Stage.READY, model.state.value.stage)
            model.choose(WhatsApp.BUSINESS)
            advanceUntilIdle()
            assertEquals(Stage.NO_FOLDER, model.state.value.stage)
        }

    @Test
    fun `a stop keeps what is saved, and the rest stays chosen`() =
        runTest(main.thread) {
            fill()
            val model = model()
            advanceUntilIdle()
            model.chooseAll()
            onSave = model::stopSaving
            model.saveChosen()
            advanceUntilIdle()
            assertEquals(Tally(1), model.state.value.result)
            assertEquals(2, model.state.value.chosen.size)
            onSave = {}
            model.saveChosen()
            advanceUntilIdle()
            assertEquals(3, gallery.map { it.name }.toSet().size)
        }
}
