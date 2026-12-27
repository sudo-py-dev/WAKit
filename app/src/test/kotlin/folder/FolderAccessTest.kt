package com.wakit.app.folder

import android.content.Context
import android.content.Intent
import com.wakit.app.clean.Bin
import com.wakit.app.clean.copiesAmong
import com.wakit.app.clean.scan
import com.wakit.app.share.WhatsApp
import com.wakit.app.status.statuses
import com.wakit.app.work.Tally
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.IOException

private const val WHATSAPP = "primary:Android/media/com.whatsapp/WhatsApp"

/** The real code of Android for documents, with a phone made for the test. */
@RunWith(RobolectricTestRunner::class)
class FolderAccessTest {
    private val phone = PhoneFiles.start()
    private val files = RuntimeEnvironment.getApplication().run { (this as Context).contentResolver }
    private val access = FolderAccess(files)

    private fun write(
        path: String,
        text: String = path,
    ) = phone.file("$WHATSAPP/Media/$path").run {
        parentFile?.mkdirs()
        writeText(text)
    }

    @Test
    fun `the whole way, choose the folder, find files, delete, and Undo`() =
        runTest {
            write(".Statuses/s.jpg")
            write("WhatsApp Images/a b.jpg", "same")
            write("WhatsApp Images/Sent/c.jpg", "same")
            assertNull(access.find(WhatsApp.REGULAR))
            assertTrue(access.accept(PhoneFiles.tree(WHATSAPP), WhatsApp.REGULAR))
            val tree = requireNotNull(access.find(WhatsApp.REGULAR))
            assertEquals(listOf("s.jpg"), tree.statuses(emptySet()).map { it.name })
            val found = tree.scan()
            assertEquals(listOf("a b.jpg", "c.jpg"), found.map { it.name }.sorted())
            assertEquals(1, tree.copiesAmong(found).size)
            val bin = Bin(tree)
            assertEquals(Tally(2), bin.put(found).second)
            assertEquals(0, tree.scan().size)
            assertEquals(Tally(2), bin.putBack(bin.files()))
            assertEquals("same", phone.file("$WHATSAPP/Media/WhatsApp Images/Sent/c.jpg").readText())
            bin.put(tree.scan())
            bin.delete(bin.files())
            assertEquals(0, bin.files().size)
            assertTrue(phone.file("$WHATSAPP/Media/.Statuses/s.jpg").exists())
        }

    @Test
    fun `another folder is refused, and its access is not kept`() {
        phone.file("primary:Pictures").mkdirs()
        assertFalse(access.accept(PhoneFiles.tree("primary:Pictures"), WhatsApp.REGULAR))
        assertFalse(access.accept(PhoneFiles.tree(WHATSAPP), WhatsApp.REGULAR)) // right name, but not there
        assertEquals(0, files.persistedUriPermissions.size)
    }

    @Test
    fun `noFolderStillSplits, access that was taken back is simply no folder`() {
        write("WhatsApp Images/a.jpg")
        val chosen = PhoneFiles.tree(WHATSAPP)
        access.accept(chosen, WhatsApp.REGULAR)
        assertNotNull(access.find(WhatsApp.REGULAR))
        assertNull(access.find(WhatsApp.BUSINESS))
        val both = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        files.releasePersistableUriPermission(chosen, both)
        assertNull(access.find(WhatsApp.REGULAR))
    }

    @Test(expected = IOException::class)
    fun `a file that is gone is an IOException, whatever Android says`() {
        write("WhatsApp Images/a.jpg")
        access.accept(PhoneFiles.tree(WHATSAPP), WhatsApp.REGULAR)
        requireNotNull(access.find(WhatsApp.REGULAR)).open("$WHATSAPP/Media/WhatsApp Images/gone.jpg")
    }
}
