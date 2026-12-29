package com.wakit.app.clean

import com.wakit.app.folder.DiskTree
import com.wakit.app.work.Tally
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.concurrent.TimeUnit

class BinTest {
    @get:Rule val temporary = TemporaryFolder()

    private val tree by lazy { DiskTree(temporary.root) }
    private val start = 1_700_000_000_000

    private fun fill() {
        tree.write("WhatsApp Images/a.jpg", "one")
        tree.write("WhatsApp Images/Sent/a.jpg", "the same name")
        tree.write("WhatsApp Voice Notes/202401/v.opus")
        tree.write("WhatsApp Documents/d.pdf")
    }

    @Test
    fun `deleted files go to the bin, and Undo brings back exactly the same`() =
        runTest {
            fill()
            val before = tree.everything()
            val bin = Bin(tree) { start }
            val (batch, count) = bin.put(tree.scan())
            assertEquals(Tally(4), count)
            assertEquals("Nothing is left outside", emptyList<WhatsAppFile>(), tree.scan())
            assertEquals("Nothing is lost", before.values.sorted(), tree.everything().values.sorted())
            assertEquals(Tally(4), bin.putBack(bin.files().filter { it.batch == batch }))
            assertEquals(before, tree.everything())
            assertFalse(tree.has("${Bin.NAME}/$batch"))
        }

    @Test
    fun `after 7 days a file is removed, and not a moment before`() =
        runTest {
            fill()
            Bin(tree) { start }.put(tree.scan())
            val week = TimeUnit.DAYS.toMillis(7)
            Bin(tree) { start + week - 1 }.removeOld()
            assertEquals(4, Bin(tree).files().size)
            Bin(tree) { start - 1 }.removeOld() // somebody turned the clock back
            assertEquals(4, Bin(tree).files().size)
            Bin(tree) { start + week }.removeOld()
            assertEquals(emptyList<BinFile>(), Bin(tree).files())
        }

    @Test
    fun `days left`() {
        val file = WhatsAppFile("1", "0", "a.jpg", 1, 1, "", "")
        assertEquals(7, BinFile(file, start).daysLeft(start))
        assertEquals(1, BinFile(file, start).daysLeft(start + TimeUnit.DAYS.toMillis(6)))
        assertEquals(7, BinFile(file, start).daysLeft(start - TimeUnit.DAYS.toMillis(3)))
    }

    @Test
    fun `many files go at once, and every one of them comes back`() =
        runTest {
            repeat(10) { tree.write("WhatsApp Images/${it % 2}/p$it.jpg", "photo $it") }
            val before = tree.everything()
            val bin = Bin(tree) { start }
            val (batch, count) = bin.put(tree.scan())
            assertEquals(Tally(10), count)
            assertEquals("Nothing is lost", before.values.sorted(), tree.everything().values.sorted())
            assertEquals(Tally(10), bin.putBack(bin.files().filter { it.batch == batch }))
            assertEquals(before, tree.everything())
        }

    @Test
    fun `a file that is gone does not stop the others`() =
        runTest {
            fill()
            val files = tree.scan()
            tree.delete(files.first().id)
            val (_, count) = Bin(tree) { start }.put(files)
            assertEquals(Tally(3, 1), count)
        }

    @Test
    fun `a new file with the same name is never overwritten`() =
        runTest {
            tree.write("WhatsApp Images/a.jpg", "old")
            val bin = Bin(tree) { start }
            bin.put(tree.scan())
            tree.write("WhatsApp Images/a.jpg", "new")
            assertEquals(Tally(0, 1), bin.putBack(bin.files()))
            assertEquals("new", tree.everything()["WhatsApp Images/a.jpg"])
            assertEquals("The old one waits in the bin", 1, bin.files().size)
        }

    @Test
    fun `stopping halfway loses nothing`() =
        runTest {
            fill()
            val before = tree.everything().values.sorted()
            val bin = Bin(tree, atOnce = 2) { start }
            try {
                bin.put(tree.scan()) { done, _ -> if (done == 2) throw CancellationException() else true }
            } catch (_: CancellationException) {
                // that is the point
            }
            assertEquals(before, tree.everything().values.sorted())
            bin.putBack(bin.files())
            assertEquals(4, tree.scan().size)
        }

    @Test
    fun `two batches in one moment do not mix`() =
        runTest {
            tree.write("WhatsApp Images/a.jpg", "first")
            val bin = Bin(tree) { start }
            bin.put(tree.scan())
            tree.write("WhatsApp Images/a.jpg", "second")
            bin.put(tree.scan())
            assertEquals(
                2,
                bin
                    .files()
                    .map { it.batch }
                    .toSet()
                    .size,
            )
        }

    @Test
    fun `statuses, wallpapers, hidden files and the bin are never offered`() =
        runTest {
            tree.write(".Statuses/s.jpg")
            tree.write("WallPaper/w.jpg")
            tree.write("WhatsApp Images/.nomedia")
            tree.write("WhatsApp Images/Private/p.jpg")
            tree.write("WhatsApp Business Video/b.mp4")
            tree.write("${Bin.NAME}/$start/WhatsApp Images/x.jpg")
            tree.write("notes.txt")
            assertEquals(listOf("b.mp4", "p.jpg"), tree.scan().map { it.name }.sorted())
        }

    @Test
    fun `emptying removes only the bin`() =
        runTest {
            fill()
            val bin = Bin(tree) { start }
            bin.put(tree.scan().filter { it.kind == Kind.PHOTOS })
            assertEquals(Tally(2), bin.delete(bin.files()))
            assertEquals(emptyList<BinFile>(), bin.files())
            assertTrue(tree.has("WhatsApp Documents/d.pdf"))
        }

    @Test
    fun `a stop while emptying keeps the rest in the bin`() =
        runTest {
            fill()
            val bin = Bin(tree, atOnce = 1) { start }
            bin.put(tree.scan())
            bin.delete(bin.files()) { done, _ -> done < 3 }
            assertEquals(1, bin.files().size)
            assertEquals(Tally(1), bin.putBack(bin.files()))
        }
}
