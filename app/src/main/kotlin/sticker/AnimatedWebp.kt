package com.wakit.app.sticker

import java.io.ByteArrayOutputStream
import java.io.IOException

/** Each picture is whole. Drawn over the one before, a see-through sticker would leave a trail. */
private const val TAKES_THE_PLACE = 0x02

/** One picture of an animated sticker, already packed as WebP, and how long it stays. */
class WebpFrame(
    val packed: ByteArray,
    val staysMs: Int,
)

/**
 * Puts packed pictures together into one animated WebP, the way WhatsApp reads it.
 * Android packs one picture only, so the moving file is joined here.
 */
internal fun animatedWebp(
    frames: List<WebpFrame>,
    sizePx: Int,
): ByteArray {
    if (frames.isEmpty()) throw IOException("No pictures")
    val body = ByteArrayOutputStream()
    body.write("WEBP".toByteArray())
    body.chunk("VP8X", vp8x(sizePx, hasAlpha = frames.any { it.packed.hasChunk("ALPH") }))
    body.chunk("ANIM", byteArrayOf(0, 0, 0, 0, 0, 0)) // see-through behind, and it goes round for ever
    frames.forEach { frame ->
        val head = ByteArrayOutputStream()
        head.write24(0) // left, in steps of two dots
        head.write24(0) // top
        head.write24(sizePx - 1)
        head.write24(sizePx - 1)
        head.write24(frame.staysMs.coerceIn(10, 10_000))
        head.write(TAKES_THE_PLACE)
        head.write(frame.packed.pictureChunks())
        body.chunk("ANMF", head.toByteArray())
    }
    val out = ByteArrayOutputStream()
    out.write("RIFF".toByteArray())
    out.write32(body.size())
    out.write(body.toByteArray())
    return out.toByteArray()
}

/** The head of a WebP that can move and can be see-through. */
private fun vp8x(
    sizePx: Int,
    hasAlpha: Boolean,
): ByteArray {
    val out = ByteArrayOutputStream()
    out.write(if (hasAlpha) 0x12 else 0x02) // it moves, and maybe it is see-through
    out.write(byteArrayOf(0, 0, 0))
    out.write24(sizePx - 1)
    out.write24(sizePx - 1)
    return out.toByteArray()
}

/** Only the picture itself: the see-through part and the colors, without the head of the file. */
private fun ByteArray.pictureChunks(): ByteArray {
    val out = ByteArrayOutputStream()
    chunks().forEach { (name, at, length) ->
        if (name == "ALPH" || name == "VP8 " || name == "VP8L") out.write(this, at, length)
    }
    if (out.size() == 0) throw IOException("Not a WebP picture")
    return out.toByteArray()
}

private fun ByteArray.hasChunk(wanted: String) = chunks().any { it.first == wanted }

/** Each part of a WebP file: its name, where it starts, and how long it is with its head. */
private fun ByteArray.chunks(): List<Triple<String, Int, Int>> {
    if (size < 12 || decodeToString(0, 4) != "RIFF" || decodeToString(8, 12) != "WEBP") {
        throw IOException("Not a WebP picture")
    }
    val found = mutableListOf<Triple<String, Int, Int>>()
    var at = 12
    while (at + 8 <= size) {
        val length = read32(at + 4)
        val whole = 8 + length + length % 2
        if (length < 0 || at + whole > size) throw IOException("Broken WebP picture")
        found += Triple(decodeToString(at, at + 4), at, whole)
        at += whole
    }
    return found
}

private fun ByteArray.read32(at: Int) =
    (this[at].toInt() and 0xFF) or
        ((this[at + 1].toInt() and 0xFF) shl 8) or
        ((this[at + 2].toInt() and 0xFF) shl 16) or
        ((this[at + 3].toInt() and 0xFF) shl 24)

private fun ByteArrayOutputStream.chunk(
    name: String,
    data: ByteArray,
) {
    write(name.toByteArray())
    write32(data.size)
    write(data)
    if (data.size % 2 == 1) write(0)
}

private fun ByteArrayOutputStream.write24(value: Int) {
    write(value and 0xFF)
    write((value shr 8) and 0xFF)
    write((value shr 16) and 0xFF)
}

private fun ByteArrayOutputStream.write32(value: Int) {
    write24(value)
    write((value shr 24) and 0xFF)
}
