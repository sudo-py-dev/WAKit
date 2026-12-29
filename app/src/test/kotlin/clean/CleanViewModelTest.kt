package com.wakit.app.clean

import androidx.core.graphics.createBitmap
import com.wakit.app.MainThread
import com.wakit.app.folder.DiskTree
import com.wakit.app.folder.FileTree
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class) // the memory is written with a part of Android
class CleanViewModelTest {
    @get:Rule val temporary = TemporaryFolder()

    @get:Rule val main = MainThread()

    private val tree by lazy { DiskTree(temporary.root) }
    private var onMove = {} // why: a test can press Stop in the middle
    private val watched by lazy {
        object : FileTree by tree {
            override fun move(
                id: String,
                from: String,
                to: String,
            ) = tree.move(id, from, to).also { onMove() }
        }
    }
    private val allowed = mutableSetOf(WhatsApp.REGULAR)

    @get:Rule val memory = TemporaryFolder()

    private fun model(): CleanViewModel {
        val finder =
            JunkFinder(main.thread, { file -> createBitmap(1, 1).takeIf { file.name != "a.jpg" } }) { WidthEye() }
        return CleanViewModel(
            { if (it in allowed) watched else null },
            WhatsApp.REGULAR,
            main.thread,
            { 1_700_000_000_000 },
            finder,
            JunkSearch(CoroutineScope(main.thread), finder),
        ) { Memory(File(memory.root, it.name)) }
    }

    private fun settle() =
        temporary.root
            .walk()
            .filter { it.isDirectory }
            .forEach { it.setLastModified(1_000_000) }

    @Test
    fun `the next time the files are there at once, and nothing is read twice`() =
        runTest(main.thread) {
            fill()
            settle()
            model().look()
            advanceUntilIdle()
            tree.opened.clear()
            tree.listed.clear()
            val again = model()
            again.look()
            advanceUntilIdle()
            assertEquals(3, again.state.value.files.size)
            assertEquals(
                listOf("b.jpg"),
                again.state.value.extraCopies
                    .map { it.name },
            )
            assertEquals(emptyList<String>(), tree.opened)
            assertTrue("${tree.listed}", tree.listed.none { it.startsWith("WhatsApp") || it == "Sent" })
        }

    @Test
    fun `the first screen says what is known, and reads none of the files`() =
        runTest(main.thread) {
            fill()
            settle()
            model().look()
            advanceUntilIdle()
            tree.opened.clear()
            tree.listed.clear()
            val again = model()
            again.recall()
            advanceUntilIdle()
            assertEquals(3, again.state.value.files.size)
            assertEquals(emptyList<String>(), tree.opened + tree.listed)
            allowed.clear()
            again.recall()
            advanceUntilIdle()
            assertEquals(0, again.state.value.files.size)
        }

    @Test
    fun `a new file is found, and only its folder is read`() =
        runTest(main.thread) {
            fill()
            settle()
            val model = model()
            model.look()
            advanceUntilIdle()
            tree.listed.clear()
            tree.write("WhatsApp Images/new.jpg", "new")
            model.look()
            advanceUntilIdle()
            assertEquals(4, model.state.value.files.size)
            assertFalse("WhatsApp Video" in tree.listed)
        }

    @Test
    fun `opening the screen again does not start a running look again`() =
        runTest(main.thread) {
            fill()
            val model = model()
            repeat(5) { model.look() }
            advanceUntilIdle()
            assertEquals(1, tree.listed.count { it == "WhatsApp Video" })
        }

    @Test
    fun `a broken memory only means that it reads again`() =
        runTest(main.thread) {
            fill()
            File(memory.root, WhatsApp.REGULAR.name).writeBytes(byteArrayOf(0, 0, 0, 1, -1, -1, -1, -1))
            val model = model()
            model.look()
            advanceUntilIdle()
            assertEquals(3, model.state.value.files.size)
        }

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
    fun `a move to the bin is on the screen at once, and nothing is read again`() =
        runTest(main.thread) {
            fill()
            settle()
            val model = model()
            model.look()
            advanceUntilIdle()
            model.chooseOnly(
                model.state.value
                    .on(Shelf.PHOTOS)
                    .map { it.id },
            )
            tree.asked.clear()
            model.moveToBin()
            advanceUntilIdle()
            assertEquals(2, model.state.value.bin.size)
            assertEquals(
                listOf("big.mp4"),
                model.state.value.files
                    .map { it.name },
            )
            assertTrue("${tree.asked}", tree.asked.none { it.endsWith("WhatsApp Video") })
        }

    @Test
    fun `what is deleted for good from a list is gone, and does not wait in the bin`() =
        runTest(main.thread) {
            fill()
            val model = model()
            model.look()
            advanceUntilIdle()
            val photos = model.state.value.on(Shelf.PHOTOS)
            model.chooseOnly(photos.map { it.id })
            model.deleteForever(photos.map { it.id }.toSet())
            advanceUntilIdle()
            assertEquals(Moved(2, 0, Target.GONE), model.state.value.moved)
            assertEquals(emptyList<BinFile>(), model.state.value.bin)
            assertEquals(
                listOf("big.mp4"),
                model.state.value.files
                    .map { it.name },
            )
            assertEquals(1, tree.everything().size)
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
            assertEquals(Moved(0, 3, Target.BIN), model.state.value.moved)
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
    fun `restoring one, deleting one, and emptying`() =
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
            model.restoreChosen()
            advanceUntilIdle()
            assertEquals(
                listOf("a.jpg"),
                model.state.value.files
                    .map { it.name },
            )
            val (first, second) =
                model.state.value.bin
                    .map { it.file.id }
            model.deleteForever(setOf(first))
            assertTrue(model.state.value.isDeleting)
            advanceUntilIdle()
            assertEquals(Moved(1, 0, Target.GONE), model.state.value.moved)
            assertEquals(
                "Only the chosen one is gone",
                listOf(second),
                model.state.value.bin
                    .map { it.file.id },
            )
            model.deleteForever(setOf(second))
            advanceUntilIdle()
            assertEquals(emptyList<BinFile>(), model.state.value.bin)
            assertEquals(1, tree.everything().size)
        }

    @Test
    fun `old junk is found, kept for the next time, and can go to the bin`() =
        runTest(main.thread) {
            fill()
            settle()
            val model = model()
            model.setMonths(6)
            model.look()
            advanceUntilIdle()
            model.findJunk()
            advanceUntilIdle()
            val found = model.state.value.on(Shelf.OLD_CARDS)
            assertEquals(listOf("b.jpg"), found.map { it.name })
            assertNull(model.state.value.search)
            assertEquals("Nothing is chosen for the person", emptySet<String>(), model.state.value.chosen)

            val again = model()
            again.setMonths(6)
            again.look()
            advanceUntilIdle()
            again.chooseOnly(found.map { it.id })
            again.findJunk()
            advanceUntilIdle()
            assertEquals(found, again.state.value.on(Shelf.OLD_CARDS))
            again.moveToBin()
            advanceUntilIdle()
            assertEquals(emptyList<WhatsAppFile>(), again.state.value.on(Shelf.OLD_CARDS))
            assertEquals(1, again.state.value.bin.size)
            assertEquals("The age stays", 6, again.state.value.months)
        }

    @Test
    fun `a stop keeps what was moved, and the rest stays chosen to go on`() =
        runTest(main.thread) {
            fill()
            // why: files go four at a time, so a stop in the middle needs more than four
            tree.write("WhatsApp Images/c.jpg", "c")
            tree.write("WhatsApp Images/d.jpg", "d")
            val model = model()
            model.look()
            advanceUntilIdle()
            model.chooseOnly(
                model.state.value.files
                    .map { it.id },
            )
            onMove = model::stopMoving
            model.moveToBin()
            advanceUntilIdle()
            val stopped = model.state.value
            assertEquals(4, stopped.bin.size)
            assertEquals(1, stopped.files.size)
            assertEquals(stopped.files.map { it.id }.toSet(), stopped.chosen)
            assertEquals(0, stopped.moved?.failed)
            assertNull(stopped.moving)
            onMove = {}
            model.moveToBin()
            advanceUntilIdle()
            assertEquals(5, model.state.value.bin.size)
        }

    @Test
    fun `a stopped search waits, until another age or Continue`() =
        runTest(main.thread) {
            fill()
            settle()
            val model = model()
            model.setMonths(6)
            model.look()
            advanceUntilIdle()
            model.findJunk()
            model.stopSearch()
            advanceUntilIdle()
            assertTrue(model.state.value.isSearchStopped)
            assertNull(model.state.value.search)
            model.findJunk()
            advanceUntilIdle()
            assertEquals(
                1,
                model.state.value
                    .on(Shelf.OLD_CARDS)
                    .size,
            )
            tree.write("WhatsApp Images/c.jpg", "came meanwhile", changed = 3_000)
            model.findJunk(again = true)
            advanceUntilIdle()
            model.findJunk() // the screen asks again when there are other files
            advanceUntilIdle()
            assertEquals(
                2,
                model.state.value
                    .on(Shelf.OLD_CARDS)
                    .size,
            )
            model.stopSearch()
            model.setMonths(12)
            assertEquals(false, model.state.value.isSearchStopped)
        }
}
