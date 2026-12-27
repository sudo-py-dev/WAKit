package com.wakit.app.sticker

import android.graphics.Bitmap

/** [done] of [all] photos. */
data class Adding(
    val done: Int,
    val all: Int,
)

data class Cropping(
    val sticker: Sticker,
    val photo: Bitmap,
    val look: Look,
    /** The photo without its background, when it was asked for once. */
    val cut: Bitmap? = null,
) {
    val isCutting get() = look.isCutOut && cut == null
    val shown get() = cut?.takeIf { look.isCutOut } ?: photo
}

sealed interface StickerResult {
    /** So many photos could not be opened. */
    data class Broken(
        val count: Int,
    ) : StickerResult

    data object Full : StickerResult

    /** Nothing stands out in the photo, so the background stays. */
    data object NotCut : StickerResult

    data object Failed : StickerResult
}

data class StickersState(
    val packs: List<Pack>? = null,
    val openId: String? = null,
    val adding: Adding? = null,
    val cropping: Cropping? = null,
    val result: StickerResult? = null,
) {
    val open get() = packs?.find { it.id == openId }
}
