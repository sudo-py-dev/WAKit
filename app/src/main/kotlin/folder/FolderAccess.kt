package com.wakit.app.folder

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.wakit.app.share.WhatsApp
import java.io.IOException

private const val PHONE_FILES = "com.android.externalstorage.documents"
private const val READ_AND_WRITE = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

/** Only the folder that the person chose. Android remembers it, and the person can take it back in its settings. */
class FolderAccess(
    private val files: ContentResolver,
) : Folders {
    override fun find(app: WhatsApp): FileTree? =
        files.persistedUriPermissions
            .filter { it.isReadPermission && it.isWritePermission && DocumentsContract.isTreeUri(it.uri) }
            .flatMap { given -> treesIn(given.uri, app) }
            .firstOrNull(::exists)

    /** False when it is not WhatsApp's folder. Then the access is not kept. */
    fun accept(
        chosen: Uri,
        app: WhatsApp,
    ): Boolean {
        if (chosen.authority != PHONE_FILES || treesIn(chosen, app).none(::exists)) return false
        return try {
            files.takePersistableUriPermission(chosen, READ_AND_WRITE)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun treesIn(
        chosen: Uri,
        app: WhatsApp,
    ) = mediaFolders(DocumentsContract.getTreeDocumentId(chosen), app).map { SafTree(files, chosen, it) }

    private fun exists(tree: FileTree) =
        try {
            tree.list(tree.root)
            true
        } catch (_: IOException) {
            false
        }

    companion object {
        fun startFor(app: WhatsApp): Uri = DocumentsContract.buildDocumentUri(PHONE_FILES, firstPlaceOf(app))
    }
}
