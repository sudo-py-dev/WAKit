package com.wakit.app.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import com.wakit.app.fit.samplePhoto
import com.wakit.app.sticker.BigSticker
import com.wakit.app.sticker.Checking
import com.wakit.app.sticker.Converted
import com.wakit.app.sticker.Cropping
import com.wakit.app.sticker.Draft
import com.wakit.app.sticker.NameDialog
import com.wakit.app.sticker.Pack
import com.wakit.app.sticker.Shape
import com.wakit.app.sticker.Source
import com.wakit.app.sticker.Sticker
import com.wakit.app.sticker.StickerActions
import com.wakit.app.sticker.StickersScreen
import com.wakit.app.sticker.StickersState
import com.wakit.app.sticker.Why
import com.wakit.app.sticker.WhyDialog
import com.wakit.app.sticker.drawSticker
import com.wakit.app.sticker.keepOnly
import com.wakit.app.sticker.sampleSure
import com.wakit.app.work.Steps
import org.junit.Test
import org.robolectric.RuntimeEnvironment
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
            StickerActions(
                picture = { _, sticker -> drawn(sticker.id, sticker.look).asImageBitmap() },
                playing = { _, sticker -> drawn(sticker.id).toDrawable(resources) },
                drawing = { drawn(it.id).toDrawable(resources) },
            ),
        )
    }

    private val resources get() = RuntimeEnvironment.getApplication().resources

    private fun drawn(
        id: Int,
        look: Crop = Crop(Shape.CIRCLE),
    ): Bitmap {
        val photo = if (id % 2 == 0) samplePhoto(300, 400) else samplePhoto(400, 300)
        return createBitmap(512, 512).also { android.graphics.Canvas(it).drawSticker(photo, look) }
    }

    private val moving = Pack("c", "Dogs", stickers = List(4) { Sticker(it) }, isAnimated = true)

    private fun draft(
        id: Int,
        isMoving: Boolean,
    ) = Draft(id, Uri.EMPTY, "Dog $id.tgs", Converted("", ByteArray(0), isMoving))

    private val broken =
        listOf(
            Draft(20, Uri.EMPTY, "Stickers.zip", why = Why.ARCHIVE),
            Draft(
                21,
                Uri.EMPTY,
                "A very long name of a file that is not a sticker at all.pdf",
                why = Why.NOT_A_STICKER,
            ),
        )
    private val check =
        Checking(
            Source.TELEGRAM,
            List(6) { draft(it, isMoving = true) } + List(2) { draft(10 + it, isMoving = false) } + broken,
            leftOut = setOf(2),
        )

    @Test fun check() = show("sticker-11-check", StickersState(listOf(full, moving), check = check.copy(packId = "c")))

    @Test fun checkFirst() =
        show("sticker-12-check-first", StickersState(emptyList(), check = check.copy(drafts = check.drafts.take(4))))

    @Test fun looking() =
        show(
            "sticker-13-looking",
            StickersState(listOf(full), check = check.copy(work = Steps(8, 20))),
        )

    @Test fun nothingGood() =
        show(
            "sticker-14-nothing",
            StickersState(listOf(full), check = check.copy(drafts = broken)),
        )

    @Test fun movingPack() = show("sticker-15-moving", StickersState(listOf(moving), "c"))

    @Test fun whyNot() = draw("dialog-8-why") { WhyDialog(broken) {} }

    @Test fun bigSticker() =
        draw("dialog-9-big") {
            BigSticker(
                moving,
                moving.stickers[0],
                StickerActions(playing = {
                    _,
                    _,
                    ->
                    drawn(0).toDrawable(resources)
                }),
                {},
            ) {}
        }

    @Test fun none() = show("sticker-1-none", StickersState(emptyList()))

    @Test fun packs() = show("sticker-2-packs", StickersState(listOf(full, short, moving)))

    @Test fun pack() = show("sticker-3-pack", StickersState(listOf(full), "a"))

    @Test fun tooFew() = show("sticker-4-too-few", StickersState(listOf(short), "b"))

    @Test fun whole() = crop("sticker-6-whole", Crop())

    @Test fun circle() = crop("sticker-7-circle", Crop(Shape.CIRCLE, 1.5f))

    @Test fun cutting() = crop("sticker-8-cutting", Crop(isCutOut = true))

    @Test fun cutOut() = crop("sticker-9-cut-out", Crop(isCutOut = true), samplePhoto(300, 400).keepOnly(sampleSure()))

    @Test fun turned() = crop("sticker-10-turned", Crop(Shape.SQUARE, turn = -20f))

    @Test fun name() = draw("dialog-6-name") { NameDialog("My stickers", {}, {}) }

    private fun crop(
        name: String,
        look: Crop,
        cut: Bitmap? = null,
    ) = show(
        name,
        StickersState(listOf(full), "a", cropping = Cropping(full.stickers[0], samplePhoto(300, 400), look, cut)),
    )
}
