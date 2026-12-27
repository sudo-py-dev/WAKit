package com.wakit.app.clean

import com.wakit.app.MainThread
import com.wakit.app.folder.DiskTree
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class CleanViewModelTest {
    @get:Rule val temporary = TemporaryFolder()

    @get:Rule val main = MainThread()

    private val tree by lazy { DiskTree(temporary.root) }
    private val allowed = mutableSetOf(WhatsApp.REGULAR)

    private fun model() =
        CleanViewModel({ if (it in allowed) tree else null }, WhatsApp.REGULAR, main.thread) { 1_700_000_000_000 }

    private fun fill() {
        tree.write("WhatsApp Video/big.mp4", "x".repeat(500))
        tree.write("WhatsApp Images/a.jpg", "same", changed = 1_000)
        tree.write("WhatsApp Images/Sent/b.jpg", "same", changed = 2_000)
    }

    @Test
    fun `nothing is chosen before, and copies suggest all but the oldest`() =
        runTest(main.thread) {
            fill()
            val model = model()
            model.look()
            advanceUntilIdle()
            val state = model.state.value
            assertEquals(Stage.READY, state.stage)
            assertEquals(emptySet<String>(), state.chosen)
            assertEquals(listOf("big.mp4", "a.jpg", "b.jpg"), state.on(Shelf.BIGGEST).map { it.name })
            assertEquals(listOf("a.jpg", "b.jpg"), state.on(Shelf.COPIES).map { it.name })
            assertEquals(listOf("b.jpg"), state.extraCopies.map { it.name })
        }

    @Test
    fun `move to the bin, then Undo`() =
        runTest(main.thread) {
            fill()
            val before = tree.everything()
            val model = model()
            model.look()
            advanceUntilIdle()
            model.chooseOnly(
                model.state.value
                    .on(Shelf.PHOTOS)
                    .map { it.id },
            )
            model.moveToBin()
            model.moveToBin() // a second tap does nothing
            advanceUntilIdle()
            val moved = requireNotNull(model.state.value.moved)
            assertEquals(2, moved.count)
            assertEquals(
                listOf("big.mp4"),
                model.state.value.files
                    .map { it.name },
            )
            assertEquals(2, model.state.value.bin.size)
            model.undo(requireNotNull(moved.batch))
            advanceUntilIdle()
            assertEquals(before, tree.everything())
            assertEquals(3, model.state.value.files.size)
        }

    @Test
    fun `access that was taken back shows the button again, and says that nothing moved`() =
        runTest(main.thread) {
            fill()
            val model = model()
            model.look()
            advanceUntilIdle()
            model.chooseOnly(
                model.state.value.files
                    .map { it.id },
            )
            allowed.clear()
            model.moveToBin()
            advanceUntilIdle()
            assertEquals(Moved(0, 3, toBin = true), model.state.value.moved)
            assertEquals(Stage.NO_FOLDER, model.state.value.stage)
            assertNull(model.state.value.moving)
            assertTrue(tree.has("WhatsApp Video/big.mp4"))
        }

    @Test
    fun `the other WhatsApp has its own access`() =
        runTest(main.thread) {
            fill()
            val model = model()
            model.look()
            model.choose(WhatsApp.BUSINESS)
            advanceUntilIdle()
            assertEquals(Stage.NO_FOLDER, model.state.value.stage)
            model.choose(WhatsApp.REGULAR)
            advanceUntilIdle()
            assertEquals(3, model.state.value.files.size)
        }

    @Test
    fun `putting back and emptying`() =
        runTest(main.thread) {
            fill()
            val model = model()
            model.look()
            advanceUntilIdle()
            model.chooseOnly(
                model.state.value.files
                    .map { it.id },
            )
            model.moveToBin()
            advanceUntilIdle()
            model.toggle(
                model.state.value.bin
                    .first { it.file.name == "a.jpg" }
                    .file.id,
            )
            model.putBackChosen()
            advanceUntilIdle()
            assertEquals(
                listOf("a.jpg"),
                model.state.value.files
                    .map { it.name },
            )
            model.emptyBin()
            advanceUntilIdle()
            assertEquals(emptyList<BinFile>(), model.state.value.bin)
            assertEquals(1, tree.everything().size)
        }
}
