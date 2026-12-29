package com.wakit.app.sticker

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.net.toUri
import com.wakit.app.WakitApp
import com.wakit.app.fit.samplePhoto
import com.wakit.app.share.WhatsApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** Asks the way WhatsApp asks. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StickerProviderTest {
    private val app = RuntimeEnvironment.getApplication() as WakitApp
    private val authority = "${app.packageName}.stickers"

    @Before
    fun aFullAndAShortPack() {
        val file = File(app.cacheDir, "photo.png")
        file.outputStream().use { samplePhoto(300, 400).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val full = app.stickers.start("Holiday", file.toUri())
        repeat(2) { app.stickers.add(full.id, file.toUri()) }
        Thread.sleep(2) // the id is the time
        app.stickers.start("Short", file.toUri())
    }

    private val full get() =
        app.stickers.packs.value
            .first { it.name == "Holiday" }
    private val short get() =
        app.stickers.packs.value
            .first { it.name == "Short" }

    private fun rows(path: String): List<Map<String, String>> =
        checkNotNull(app.contentResolver.query(link(path), null, null, null, null)).use { cursor ->
            List(cursor.count) { row ->
                cursor.moveToPosition(row)
                cursor.columnNames.associateWith { cursor.getString(cursor.getColumnIndexOrThrow(it)) }
            }
        }

    private fun link(path: String): Uri = "content://$authority/$path".toUri()

    @Test
    fun `WhatsApp gets the pack with all that it needs`() {
        val pack = rows("metadata/${full.id}").single()
        assertEquals(full.id, pack["sticker_pack_identifier"])
        assertEquals("Holiday", pack["sticker_pack_name"])
        assertEquals("WAKit", pack["sticker_pack_publisher"])
        assertEquals("${full.version}", pack["image_data_version"])
        assertTrue(Regex("[\\w.,' -]{1,128}").matches(full.id))
        assertEquals(listOf(full.id), rows("metadata").map { it["sticker_pack_identifier"] })

        val stickers = rows("stickers/${full.id}")
        assertEquals(full.stickers.map { it.file }, stickers.map { it["sticker_file_name"] })
        assertTrue(stickers.all { it["sticker_emoji"].orEmpty().isNotEmpty() })
        (stickers.map { it["sticker_file_name"] } + pack["sticker_pack_icon"]).forEach { name ->
            val asset = link("stickers_asset/${full.id}/$name")
            app.contentResolver.openInputStream(asset).use { assertTrue(checkNotNull(it).read() >= 0) }
        }
        assertEquals("image/webp", app.contentResolver.getType(link("stickers_asset/${full.id}/1-0.webp")))
    }

    @Test
    fun `a pack that is not finished stays here`() {
        assertEquals(0, rows("metadata/${short.id}").size)
        assertEquals(0, rows("stickers/${short.id}").size)
    }

    @Test
    fun `the photos and other files cannot be read`() {
        listOf("${full.id}/${full.stickers[0].source}", "${full.id}/..%2Fpacks.json", "x/y.webp").forEach {
            assertThrows(it, FileNotFoundException::class.java) {
                app.contentResolver.openInputStream(link("stickers_asset/$it"))
            }
        }
        assertThrows(FileNotFoundException::class.java) {
            app.contentResolver.openOutputStream(link("stickers_asset/${full.id}/${full.stickers[0].file}"))
        }
    }

    @Test
    fun `a moving pack says it is moving, and a still one does not`() {
        val moving = app.stickers.addReady(null, "Moving", movingSticker(), isMoving = true)
        val still = app.stickers.addReady(null, "Still", movingSticker(), isMoving = false)
        assertEquals("1", rows("metadata/${moving.id}").single()["animated_sticker_pack"])
        assertEquals("0", rows("metadata/${still.id}").single()["animated_sticker_pack"])
    }

    @Test
    fun `a moving sticker cannot be cropped into a still one`() {
        val moving = app.stickers.addReady(null, "Moving", movingSticker(), isMoving = true)
        val sticker = moving.stickers.single()
        assertThrows(IOException::class.java) {
            app.stickers.crop(moving.id, sticker.id, Look())
        }
        // and a still sticker cannot join it either
        assertThrows(MixedKinds::class.java) {
            app.stickers.addReady(moving.id, "Moving", movingSticker(), isMoving = false)
        }
    }

    /** A small animated WebP, the way the converter makes one. */
    private fun movingSticker(): ByteArray {
        val frame = packedPicture()
        return animatedWebp(listOf(WebpFrame(frame, 67), WebpFrame(frame, 67)), STICKER_PX)
    }

    private fun packedPicture(): ByteArray {
        val body = ByteArrayOutputStream()
        body.write("WEBP".toByteArray())
        body.write("VP8 ".toByteArray())
        body.write(byteArrayOf(4, 0, 0, 0, 1, 2, 3, 4))
        val out = ByteArrayOutputStream()
        out.write("RIFF".toByteArray())
        out.write(byteArrayOf(body.size().toByte(), 0, 0, 0))
        out.write(body.toByteArray())
        return out.toByteArray()
    }

    @Test
    fun `only WhatsApp has the permission`() {
        val info = checkNotNull(app.packageManager.resolveContentProvider(authority, PackageManager.GET_META_DATA))
        assertEquals("com.whatsapp.sticker.READ", info.readPermission)
        val intent = addPack(app, full, WhatsApp.BUSINESS)
        assertEquals(authority, intent.getStringExtra("sticker_pack_authority"))
        assertEquals("com.whatsapp.w4b", intent.`package`)
    }
}
