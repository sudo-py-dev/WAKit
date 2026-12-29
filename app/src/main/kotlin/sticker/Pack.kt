package com.wakit.app.sticker

import org.json.JSONArray
import org.json.JSONObject

/** WhatsApp's rule for each pack. */
const val FEWEST_STICKERS = 3
const val MOST_STICKERS = 30

/** Each change gets a new [change], so nobody shows an old picture. */
data class Sticker(
    val id: Int,
    val look: Look = Look(),
    val change: Int = 0,
) {
    val file get() = "$id-$change.webp"
    val source get() = "$id.photo"

    /** The photo without its background, ready to draw. */
    val cut get() = "$id.cut"
    val shown get() = if (look.isCutOut) cut else source
    val files get() = setOf(file, source, shown)
}

/** [version] rises with each change, and WhatsApp reads the pack again. */
data class Pack(
    val id: String,
    val name: String,
    val version: Int = 1,
    val nextSticker: Int = 1,
    val stickers: List<Sticker> = emptyList(),
    /** WhatsApp wants a pack to be all still or all moving, never both. */
    val isAnimated: Boolean = false,
) {
    val missing get() = (FEWEST_STICKERS - stickers.size).coerceAtLeast(0)
    val room get() = (MOST_STICKERS - stickers.size).coerceAtLeast(0)

    /** The icon is made from the first sticker. */
    val tray get() = stickers.firstOrNull()?.let { "tray-${it.id}-${it.change}.png" }
    val files get() = stickers.flatMap { it.files } + listOfNotNull(tray)
}

internal fun List<Pack>.toJson(): String = JSONArray(map { it.toJson() }).toString()

private fun Pack.toJson() =
    JSONObject()
        .put("id", id)
        .put("name", name)
        .put("version", version)
        .put("nextSticker", nextSticker)
        .put("stickers", JSONArray(stickers.map { it.toJson() }))
        .put("animated", isAnimated)

private fun Sticker.toJson() =
    JSONObject()
        .put("id", id)
        .put("change", change)
        .put("shape", look.shape.name)
        .put("zoom", look.zoom.toDouble())
        .put("x", look.middleX.toDouble())
        .put("y", look.middleY.toDouble())
        .put("cut", look.isCutOut)
        .put("turn", look.turn.toDouble())

internal fun packsFrom(json: String): List<Pack> = JSONArray(json).objects().map { it.toPack() }

private fun JSONArray.objects() = List(length(), ::getJSONObject)

private fun JSONObject.toPack() =
    Pack(
        id = getString("id"),
        name = getString("name"),
        isAnimated = optBoolean("animated"),
        version = getInt("version"),
        nextSticker = getInt("nextSticker"),
        stickers = getJSONArray("stickers").objects().map { it.toSticker() },
    )

private fun JSONObject.toSticker() =
    Sticker(
        id = getInt("id"),
        look =
            Look(
                Shape.valueOf(getString("shape")),
                part("zoom"),
                part("x"),
                part("y"),
                // A pack of an older version does not have these two
                optBoolean("cut"),
                optDouble("turn", 0.0).toFloat(),
            ),
        change = getInt("change"),
    )

private fun JSONObject.part(name: String) = getDouble(name).toFloat()
