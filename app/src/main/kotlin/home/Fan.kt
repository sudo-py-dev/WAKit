package com.wakit.app.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.util.lerp
import com.wakit.app.ui.theme.Space
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import com.wakit.app.ui.theme.Size as AppSize

/** Where one strip or card is now. [window]: where the whole picture starts, that it shows a part of. */
internal class Strip(
    val place: Rect,
    val turn: Float,
    val window: Offset,
)

/** Works out the place of each part, on its way from the whole picture over strips to a hand of cards. */
internal class Fan(
    private val stage: Size,
    private val room: ClosedFloatingPointRange<Float>,
    private val count: Int,
    motion: CutMotion,
    private val isRtl: Boolean,
    private val density: Float,
) {
    private val high = room.endInclusive - room.start

    /** On a low stage there is no room for cards, so the picture stays whole behind the words. */
    val hasRoom = high >= AppSize.cardMin.value * density
    val apart = motion.apart.value.coerceIn(0f, MOST)
    val cards = motion.cards.value.coerceIn(0f, 1f)
    private val spread = motion.cards.value.coerceIn(0f, MOST)
    private val breath = motion.breath.value

    fun strip(index: Int): Strip {
        // Time runs with the reading, so in Hebrew the first part is on the right
        val place = if (isRtl) count - 1 - index else index
        val strip = cut(place)
        val card = card(place)
        val now =
            Rect(
                lerp(strip.left, card.left, spread),
                lerp(strip.top, card.top, spread),
                lerp(strip.right, card.right, spread),
                lerp(strip.bottom, card.bottom, spread),
            )
        val window = Offset((now.center.x - strip.center.x), 0f)
        return Strip(now, side(place) * TURN * spread, window)
    }

    private fun cut(place: Int): Rect {
        val wide = stage.width / count
        val gap = GAP * density * apart
        val away = (if (place % 2 == 0) -1 else 1) * STEP * density
        val top = lerp(0f, room.start + STEP * density + away, apart)
        val bottom = lerp(stage.height, room.endInclusive - STEP * density + away, apart)
        return Rect(wide * place + gap / 2, top, wide * (place + 1) - gap / 2, bottom)
    }

    private fun card(place: Int): Rect {
        val tall = minOf(high * PART_OF_ROOM, AppSize.card.value * density)
        val wide = tall * SHAPE
        val far =
            if (count > 1) minOf(wide / 2, (stage.width - wide - 2 * Space.l.value * density) / (count - 1)) else 0f
        val side = side(place)
        // Three slow breaths, that grow and end by themselves
        val breathing = sin((breath * BREATHS + place * LATER) * 2 * PI.toFloat()) * sin(breath * PI.toFloat())
        val left = stage.width / 2 - wide / 2 + (place - (count - 1) / 2f) * far
        val top = room.start + (high - tall) / 2 + (abs(side) * side(count - 1) * DROP + breathing * FLOAT) * density
        return Rect(left, top, left + wide, top + tall)
    }

    /** From -1 for the first one to 1 for the last one. */
    private fun side(place: Int) = if (count == 1) 0f else 2f * place / (count - 1) - 1

    private companion object {
        /** A spring may go a little too far. */
        const val MOST = 1.12f
        const val GAP = 8f
        const val STEP = 8f
        const val SHAPE = 0.6f
        const val PART_OF_ROOM = 0.84f
        const val TURN = 9f
        const val DROP = 12f
        const val FLOAT = 5f
        const val BREATHS = 3f
        const val LATER = 0.19f
    }
}
