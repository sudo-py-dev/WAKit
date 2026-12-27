package com.wakit.app.share

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore.MediaColumns
import com.wakit.app.folder.DiskTree
import com.wakit.app.status.WhatsAppStatuses
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.io.IOException

/** A gallery that keeps its rows in a map. */
class TestGallery : ContentProvider() {
    val rows = mutableMapOf<Uri, ContentValues>()

    fun file(uri: Uri) = File(requireNotNull(context).cacheDir, "media${uri.lastPathSegment}")

    override fun onCreate() = true

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ) = ContentUris.withAppendedId(uri, rows.size + 1L).also { rows[it] = ContentValues(values) }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        where: String?,
        args: Array<String>?,
    ) = 1.also { rows.getValue(uri).putAll(values) }

    override fun delete(
        uri: Uri,
        where: String?,
        args: Array<String>?,
    ) = if (rows.remove(uri) == null) 0 else 1

    override fun query(
        uri: Uri,
        columns: Array<String>?,
        where: String?,
        args: Array<String>?,
        order: String?,
    ) = MatrixCursor(columns).apply {
        val start = args?.single().orEmpty().removeSuffix("%")
        rows
            .filter { (key, row) ->
                "$key".startsWith("$uri/") &&
                    row.getAsString(MediaColumns.DISPLAY_NAME).startsWith(start)
            }.forEach { (key, row) ->
                addRow(arrayOf<Any>(ContentUris.parseId(key), row.getAsString(MediaColumns.DISPLAY_NAME), 1_000L))
            }
    }

    override fun getType(uri: Uri) = null

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor = ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.parseMode("rwt"))
}

@RunWith(RobolectricTestRunner::class)
class AlbumTest {
    @get:Rule val temporary = TemporaryFolder()

    private val gallery = Robolectric.setupContentProvider(TestGallery::class.java, "media")
    private val album = Album(RuntimeEnvironment.getApplication().contentResolver)
    private val tree by lazy { DiskTree(temporary.root) }
    private val statuses = WhatsAppStatuses({ tree }, album)

    @Test
    fun savedTwiceIsOneCopy() {
        tree.write(".Statuses/abc.jpg", "picture")
        val status = requireNotNull(statuses.find(WhatsApp.REGULAR)).new.single()
        statuses.save(WhatsApp.REGULAR, status)
        statuses.save(WhatsApp.REGULAR, status)
        val (uri, row) = gallery.rows.entries.single()
        assertEquals("picture", gallery.file(uri).readText())
        assertEquals("Status abc.jpg", row.getAsString(MediaColumns.DISPLAY_NAME))
        assertEquals("Pictures/WAKit/", row.getAsString(MediaColumns.RELATIVE_PATH).trimEnd('/') + "/")
        assertEquals("Seen by other apps", 0, row.getAsInteger(MediaColumns.IS_PENDING))
        val found = requireNotNull(statuses.find(WhatsApp.REGULAR))
        assertEquals(true, found.new.single().isSaved)
        assertEquals("$uri", found.saved.single().link)
    }

    @Test
    fun `a status that is gone leaves nothing in the gallery`() {
        tree.write(".Statuses/abc.mp4")
        val status = requireNotNull(statuses.find(WhatsApp.REGULAR)).new.single()
        tree.delete(status.id)
        assertThrows(IOException::class.java) { statuses.save(WhatsApp.REGULAR, status) }
        assertEquals(0, gallery.rows.size)
    }
}
