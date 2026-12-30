package com.wakit.app.sticker

import android.graphics.Bitmap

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

enum class StickerResult {
    /** Only so many files at once. */
    TOO_MANY,

    /** Nothing stands out in the photo, so the background stays. */
    NOT_CUT,
    FAILED,
}

data class StickersState(
    val packs: List<Pack>? = null,
    val openId: String? = null,
    val check: Checking? = null,
    val cropping: Cropping? = null,
    val result: StickerResult? = null,
) {
    val open get() = packs?.find { it.id == openId }
}
