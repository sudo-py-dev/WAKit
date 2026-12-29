package com.wakit.app.sticker

import android.graphics.Bitmap
import com.wakit.app.work.Steps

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

    /** So many Telegram files could not be changed. */
    data class BrokenFiles(
        val count: Int,
    ) : StickerResult

    /** The open pack is all still or all moving, and these are the other kind. */
    data object Mixed : StickerResult

    /** A moving sticker cannot be cropped, or the pack would mix the two kinds. */
    data object Moving : StickerResult

    data object Full : StickerResult

    /** Nothing stands out in the photo, so the background stays. */
    data object NotCut : StickerResult

    data object Failed : StickerResult
}

data class StickersState(
    val packs: List<Pack>? = null,
    val openId: String? = null,
    val adding: Steps? = null,
    val cropping: Cropping? = null,
    val result: StickerResult? = null,
) {
    val open get() = packs?.find { it.id == openId }
}
