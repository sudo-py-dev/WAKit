package com.wakit.app.clean

import com.wakit.app.folder.DiskTree
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CopiesTest {
    @get:Rule val temporary = TemporaryFolder()

    private val tree by lazy { DiskTree(temporary.root) }

    @Test
    fun `the oldest is kept, the others are its copies`() =
        runTest {
            tree.write("WhatsApp Images/new.jpg", "same", changed = 3_000)
            tree.write("WhatsApp Images/Sent/old.jpg", "same", changed = 1_000)
            tree.write("WhatsApp Documents/middle.jpg", "same", changed = 2_000)
            tree.write("WhatsApp Images/other.jpg", "diff", changed = 1_000)
            val groups = tree.copiesAmong(tree.scan())
            assertEquals(listOf(listOf("old.jpg", "middle.jpg", "new.jpg")), groups.map { g -> g.map { it.name } })
        }

    @Test
    fun `a difference at the very end counts`() =
        runTest {
            val long = "x".repeat(200_000)
            tree.write("WhatsApp Video/a.mp4", long + "1")
            tree.write("WhatsApp Video/b.mp4", long + "2")
            tree.write("WhatsApp Video/c.mp4", long + "1")
            assertEquals(listOf(listOf("a.mp4", "c.mp4")), tree.copiesAmong(tree.scan()).map { g -> g.map { it.name } })
        }

    @Test
    fun `files of different sizes are not even read, and empty ones are no copies`() =
        runTest {
            repeat(50) { tree.write("WhatsApp Images/$it.jpg", "x".repeat(it + 1)) }
            repeat(3) { tree.write("WhatsApp Images/empty$it.jpg", "") }
            assertEquals(emptyList<List<WhatsAppFile>>(), tree.copiesAmong(tree.scan()))
            assertEquals(emptyList<String>(), tree.opened)
        }

    @Test
    fun `a file that goes away meanwhile is no copy`() =
        runTest {
            tree.write("WhatsApp Images/a.jpg", "same")
            tree.write("WhatsApp Images/b.jpg", "same")
            val files = tree.scan()
            tree.delete(files.last().id)
            assertEquals(emptyList<List<WhatsAppFile>>(), tree.copiesAmong(files))
        }
}
