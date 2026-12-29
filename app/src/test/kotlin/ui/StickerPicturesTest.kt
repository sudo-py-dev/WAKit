package com.wakit.app.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import com.wakit.app.fit.samplePhoto
import com.wakit.app.sticker.Cropping
import com.wakit.app.sticker.NameDialog
import com.wakit.app.sticker.Pack
import com.wakit.app.sticker.ReadySticker
import com.wakit.app.sticker.Shape
import com.wakit.app.sticker.Sticker
import com.wakit.app.sticker.StickerActions
import com.wakit.app.sticker.StickersScreen
import com.wakit.app.sticker.StickersState
import com.wakit.app.sticker.TelegramActions
import com.wakit.app.sticker.TelegramScreen
import com.wakit.app.sticker.TelegramState
import com.wakit.app.sticker.drawSticker
import com.wakit.app.sticker.keepOnly
import com.wakit.app.sticker.sampleSure
import com.wakit.app.work.Steps
import org.junit.Test
import com.wakit.app.sticker.Look as Crop

class StickerPicturesTest(
    look: Look,
) : Pictures(look) {
    private val full = Pack("a", "Holiday", stickers = List(7) { Sticker(it, Crop(Shape.entries[it % 3])) })
    private val short =
        Pack("b", "A long name for the stickers of the whole family", stickers = List(2) { Sticker(it) })

    private fun show(
        name: String,
        state: StickersState,
    ) = draw(name) {
        StickersScreen(
            state,
            StickerActions(picture = { _, sticker ->
                val photo = if (sticker.id % 2 == 0) samplePhoto(300, 400) else samplePhoto(400, 300)
                createBitmap(
                    512,
                    512,
                ).also { android.graphics.Canvas(it).drawSticker(photo, sticker.look) }.asImageBitmap()
            }),
        )
    }

    @Test fun none() = show("sticker-1-none", StickersState(emptyList()))

    @Test fun packs() = show("sticker-2-packs", StickersState(listOf(full, short)))

    @Test fun pack() = show("sticker-3-pack", StickersState(listOf(full), "a"))

    @Test fun tooFew() = show("sticker-4-too-few", StickersState(listOf(short), "b"))

    @Test fun adding() = show("sticker-5-adding", StickersState(listOf(full), "a", Steps(4, 12)))

    @Test fun whole() = crop("sticker-6-whole", Crop())

    @Test fun circle() = crop("sticker-7-circle", Crop(Shape.CIRCLE, 1.5f))

    @Test fun cutting() = crop("sticker-8-cutting", Crop(isCutOut = true))

    @Test fun cutOut() = crop("sticker-9-cut-out", Crop(isCutOut = true), samplePhoto(300, 400).keepOnly(sampleSure()))

    @Test fun turned() = crop("sticker-10-turned", Crop(Shape.SQUARE, turn = -20f))

    @Test fun name() = draw("dialog-6-name") { NameDialog("My stickers", {}, {}) }

    @Test fun telegramNone() = telegram("telegram-1-none", TelegramState())

    @Test fun telegramReady() =
        telegram(
            "telegram-2-ready",
            TelegramState(
                ready =
                    listOf(
                        ReadySticker(
                            "cat.webp",
                            41_000,
                            isMoving = false,
                            saved = Uri.parse("content://media/external/images/media/1"),
                        ),
                        ReadySticker(
                            "wave.webm",
                            186_000,
                            isMoving = true,
                            saved = Uri.parse("content://media/external/images/media/2"),
                        ),
                    ),
                broken = 1,
            ),
        )

    private fun telegram(
        name: String,
        state: TelegramState,
    ) = draw(name) { TelegramScreen(state, TelegramActions()) }

    private fun crop(
        name: String,
        look: Crop,
        cut: Bitmap? = null,
    ) = show(
        name,
        StickersState(listOf(full), "a", cropping = Cropping(full.stickers[0], samplePhoto(300, 400), look, cut)),
    )
}
