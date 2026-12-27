package com.wakit.app.folder

import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import org.robolectric.Robolectric
import java.io.File
import java.io.FileNotFoundException

/** Works like Android's own provider of the phone's files: `primary:Folder/file`. */
class PhoneFiles : DocumentsProvider() {
    private val disk get() = File(requireNotNull(context).cacheDir, "disk")

    fun file(id: String) = File(disk, id.removePrefix("primary:"))

    private fun idOf(file: File) = "primary:" + file.relativeTo(disk).path

    override fun onCreate() = true

    override fun isChildDocument(
        parent: String,
        child: String,
    ) = file(child).path.startsWith(file(parent).path + "/")

    override fun queryRoots(columns: Array<String>?) = MatrixCursor(emptyArray())

    override fun queryDocument(
        id: String,
        columns: Array<String>,
    ): Cursor = MatrixCursor(columns).apply { add(file(id), columns) }

    override fun queryChildDocuments(
        parent: String,
        columns: Array<String>,
        order: String?,
    ): Cursor {
        val files = file(parent).listFiles() ?: throw FileNotFoundException(parent)
        return MatrixCursor(columns).apply { files.sorted().forEach { add(it, columns) } }
    }

    private fun MatrixCursor.add(
        file: File,
        columns: Array<String>,
    ) = addRow(
        columns.map {
            when (it) {
                Document.COLUMN_DOCUMENT_ID -> idOf(file)
                Document.COLUMN_DISPLAY_NAME -> file.name
                Document.COLUMN_SIZE -> file.length()
                Document.COLUMN_LAST_MODIFIED -> file.lastModified()
                Document.COLUMN_MIME_TYPE -> if (file.isDirectory) Document.MIME_TYPE_DIR else mimeOf(file)
                else -> null
            }
        },
    )

    private fun mimeOf(file: File) =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension) ?: "application/octet-stream"

    override fun openDocument(
        id: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor = ParcelFileDescriptor.open(file(id), ParcelFileDescriptor.parseMode(mode))

    override fun createDocument(
        parent: String,
        mime: String,
        name: String,
    ): String = idOf(File(file(parent), name).also { check(it.mkdir()) })

    override fun moveDocument(
        id: String,
        from: String,
        to: String,
    ): String {
        val target = File(file(to), file(id).name)
        check(!target.exists()) { "Already exists" }
        check(file(id).renameTo(target)) { "Failed to move" }
        return idOf(target)
    }

    override fun deleteDocument(id: String) = check(file(id).deleteRecursively())

    companion object {
        const val AUTHORITY = "com.android.externalstorage.documents"

        fun start(): PhoneFiles {
            val info =
                ProviderInfo().apply {
                    authority = AUTHORITY
                    exported = true
                    grantUriPermissions = true
                    readPermission = android.Manifest.permission.MANAGE_DOCUMENTS
                    writePermission = android.Manifest.permission.MANAGE_DOCUMENTS
                }
            return Robolectric.buildContentProvider(PhoneFiles::class.java).create(info).get()
        }

        fun tree(id: String): Uri = DocumentsContract.buildTreeDocumentUri(AUTHORITY, id)
    }
}
