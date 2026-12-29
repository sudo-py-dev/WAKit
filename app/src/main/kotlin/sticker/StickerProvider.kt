package com.wakit.app.sticker

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.wakit.app.WakitApp
import java.io.FileNotFoundException

/** The names are WhatsApp's own, and may not change. */
private val PACK_COLUMNS =
    arrayOf(
        "sticker_pack_identifier",
        "sticker_pack_name",
        "sticker_pack_publisher",
        "sticker_pack_icon",
        "android_play_store_link",
        "ios_app_download_link",
        "sticker_pack_publisher_email",
        "sticker_pack_publisher_website",
        "sticker_pack_privacy_policy_website",
        "sticker_pack_license_agreement_website",
        "image_data_version",
        "whatsapp_will_not_cache_stickers",
        "animated_sticker_pack",
    )
private val STICKER_COLUMNS = arrayOf("sticker_file_name", "sticker_emoji", "sticker_accessibility_text")
private const val PUBLISHER = "WAKit"

/** WhatsApp wants one with each sticker, for its search. */
private const val EMOJI = "🙂"

/** WhatsApp reads the packs here. Android lets only WhatsApp in, and nothing can be changed from outside. */
class StickerProvider : ContentProvider() {
    private val store get() = (context?.applicationContext as WakitApp).stickers

    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        // A pack that is not finished would be refused
        val packs = store.packs.value.filter { it.missing == 0 }
        val path = uri.pathSegments
        val asked = packs.filter { path.size == 1 || it.id == path.getOrNull(1) }
        return when (path.firstOrNull()) {
            "metadata" -> MatrixCursor(PACK_COLUMNS).apply { asked.forEach { addRow(it.row()) } }
            "stickers" ->
                MatrixCursor(STICKER_COLUMNS).apply {
                    asked.flatMap { it.stickers }.forEach { addRow(arrayOf(it.file, EMOJI, "")) }
                }
            else -> throw IllegalArgumentException("Unknown: $uri")
        }
    }

    private fun Pack.row() =
        arrayOf<Any>(
            id,
            name,
            PUBLISHER,
            tray.orEmpty(),
            "",
            "",
            "",
            "",
            "",
            "",
            "$version",
            0,
            if (isAnimated) 1 else 0,
        )

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor {
        val path = uri.pathSegments
        val file =
            if (mode == "r" &&
                path.size == 3 &&
                path[0] == "stickers_asset"
            ) {
                store.file(path[1], path[2])
            } else {
                null
            }
        // The photo that a sticker was made from is nobody else's
        if (file == null || file.extension == "photo") throw FileNotFoundException("$uri")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String {
        val name = uri.lastPathSegment.orEmpty()
        val kind = if (uri.pathSegments.size == 1) "dir" else "item"
        return when {
            name.endsWith(".webp") -> "image/webp"
            name.endsWith(".png") -> "image/png"
            else -> "vnd.android.cursor.$kind/vnd.${uri.authority}.${uri.pathSegments.firstOrNull()}"
        }
    }

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = throw UnsupportedOperationException()

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException()

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException()
}
