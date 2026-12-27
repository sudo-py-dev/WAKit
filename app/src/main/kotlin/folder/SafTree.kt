package com.wakit.app.folder

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.IOException
import java.io.InputStream

private val COLUMNS =
    arrayOf(
        Document.COLUMN_DOCUMENT_ID,
        Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_SIZE,
        Document.COLUMN_LAST_MODIFIED,
        Document.COLUMN_MIME_TYPE,
    )

/** The folder, read and changed through Android's own file provider. */
class SafTree(
    private val files: ContentResolver,
    private val tree: Uri,
    override val root: String,
) : FileTree {
    override fun list(folder: String): List<Entry> =
        safely {
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, folder)
            files.query(children, COLUMNS, null, null)?.use { row ->
                generateSequence { row.takeIf { it.moveToNext() } }
                    .map {
                        val mime = it.getString(4).orEmpty()
                        Entry(
                            id = it.getString(0),
                            name = it.getString(1).orEmpty(),
                            size = it.getLong(2),
                            changed = it.getLong(3),
                            mime = mime,
                            isFolder = mime == Document.MIME_TYPE_DIR,
                        )
                    }.toList()
            }
        }

    override fun changed(folder: String): Long =
        safely {
            files.query(uri(folder), arrayOf(Document.COLUMN_LAST_MODIFIED), null, null)?.use { row ->
                if (row.moveToFirst()) row.getLong(0) else null
            }
        }

    override fun link(id: String) = uri(id).toString()

    override fun open(id: String): InputStream = safely { files.openInputStream(uri(id)) }

    override fun makeFolder(
        parent: String,
        name: String,
    ): String =
        safely {
            DocumentsContract
                .createDocument(files, uri(parent), Document.MIME_TYPE_DIR, name)
                ?.let(DocumentsContract::getDocumentId)
        }

    override fun move(
        id: String,
        from: String,
        to: String,
    ) {
        safely { DocumentsContract.moveDocument(files, uri(id), uri(from), uri(to)) }
    }

    override fun delete(id: String) {
        safely { DocumentsContract.deleteDocument(files, uri(id)).takeIf { it } }
    }

    private fun uri(id: String) = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    /** The provider answers in many ways when a file is gone or access was taken back. Here it is always one. */
    private fun <T : Any> safely(block: () -> T?): T =
        try {
            block() ?: throw IOException("No answer")
        } catch (e: RuntimeException) {
            throw IOException(e)
        }
}
