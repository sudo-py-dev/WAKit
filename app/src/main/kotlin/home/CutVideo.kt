package com.wakit.app.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import com.wakit.app.R
import com.wakit.app.split.SplitActions
import com.wakit.app.split.SplitState
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Motion
import com.wakit.app.ui.theme.OnPicture
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Stage
import com.wakit.app.ui.theme.Size as AppSize

/** More strips would be too thin. With more parts each strip stands for some of them. */
internal const val MOST_STRIPS = 5

/** The last video while it is cut, and then its first parts as a hand of cards. [room] is what the words leave free. */
@Composable
internal fun CutVideo(
    state: SplitState,
    motion: CutMotion,
    actions: SplitActions,
    room: () -> ClosedFloatingPointRange<Float>,
) {
    val job = state.job ?: return
    val count = minOf(job.parts.size, MOST_STRIPS)
    val isCards = state.shape == StageShape.CARDS
    val picture by produceState<ImageBitmap?>(null, job.id) { value = actions.frame(job, job.parts.first()) }
    // Only when the cutting is over, because a phone can open only a few videos at once
    val frames by produceState(emptyList<ImageBitmap?>(), job.id, isCards) {
        if (isCards) for (part in job.parts.take(count)) value += actions.frame(job, part)
    }
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.titleMedium.copy(color = Stage.text)
    val signs = Signs(painterResource(R.drawable.ic_content_cut), painterResource(R.drawable.ic_check))
    val checks =
        List(count) {
            val isMade = !isCards && state.progress * count >= it + 1
            animateFloatAsState(if (isMade) 1f else 0f, Motion.done(), label = "made")
        }
    Canvas(Modifier.fillMaxSize()) {
        if (motion.isWhole) return@Canvas
        val fan = Fan(size, room(), count, motion, layoutDirection == LayoutDirection.Rtl, density)
        if (!fan.hasRoom) return@Canvas
        drawRect(Stage.back)
        repeat(count) { index ->
            val strip = fan.strip(index)
            val filled = if (isCards) 1f else (state.progress * count - index).coerceIn(0f, 1f)
            rotate(strip.turn, strip.place.bottomCenter) {
                strip(strip, picture, frames.getOrNull(index), filled, fan)
                if (fan.cards > 0f) number(strip.place, measurer.measure("${index + 1}", style), fan.cards)
                check(strip.place, signs.check, checks[index], fan.apart.coerceAtMost(1f) * (1f - fan.cards))
            }
        }
        if (fan.apart == 0f) scissors(count, motion.cut.value, signs.cut)
    }
}

private class Signs(
    val cut: Painter,
    val check: Painter,
)

private fun DrawScope.strip(
    strip: Strip,
    whole: ImageBitmap?,
    own: ImageBitmap?,
    filled: Float,
    fan: Fan,
) {
    val place = strip.place
    val round = CornerRadius(lerp(0f, Corner.card.toPx(), fan.apart))
    val edge = Path().apply { addRoundRect(RoundRect(place, round)) }
    clipPath(edge) {
        drawRect(Stage.glow, place.topLeft, place.size)
        // A window on the whole picture, that goes with the card when it becomes one
        if (whole != null) cover(whole, Rect(strip.window, size), 1f)
        if (own != null) cover(own, place, fan.cards)
        val open = place.height * (1f - filled)
        drawRect(
            Stage.shade,
            place.topLeft,
            Size(place.width, open),
            alpha = (fan.apart * (1f - fan.cards)).coerceAtMost(1f),
        )
        if (filled > 0f && filled < 1f) {
            drawRect(
                Stage.main,
                place.topLeft + Offset(0f, open),
                Size(place.width, Space.hair.toPx()),
                fan.apart.coerceAtMost(1f),
            )
        }
    }
    if (fan.cards > 0f) drawPath(edge, Stage.text, fan.cards, Stroke(Space.hair.toPx()))
}

/** The picture fills [place], and what is too much is cut off by the clip around it. */
private fun DrawScope.cover(
    picture: ImageBitmap,
    place: Rect,
    alpha: Float,
) {
    val scale = maxOf(place.width / picture.width, place.height / picture.height)
    val wide = picture.width * scale
    val high = picture.height * scale
    drawImage(
        picture,
        dstOffset = IntOffset((place.center.x - wide / 2).toInt(), (place.center.y - high / 2).toInt()),
        dstSize = IntSize(wide.toInt() + 1, high.toInt() + 1),
        alpha = alpha,
    )
}

private fun DrawScope.number(
    place: Rect,
    text: TextLayoutResult,
    alpha: Float,
) {
    val edge = Space.s.toPx()
    val side = maxOf(text.size.width, text.size.height) + Space.xs.toPx()
    val start = if (layoutDirection == LayoutDirection.Rtl) place.right - edge - side else place.left + edge
    val middle = Offset(start + side / 2, place.top + edge + side / 2)
    drawCircle(OnPicture.back, side / 2, middle, alpha)
    drawText(text, topLeft = middle - Offset(text.size.width / 2f, text.size.height / 2f), alpha = alpha)
}

private fun DrawScope.check(
    place: Rect,
    sign: Painter,
    grown: State<Float>,
    alpha: Float,
) {
    if (grown.value <= 0f || alpha <= 0f) return
    scale(grown.value, place.center) {
        drawCircle(Stage.main, AppSize.icon.toPx() * 0.75f, place.center, alpha)
        sign(sign, place.center, alpha)
    }
}

private fun DrawScope.sign(
    sign: Painter,
    middle: Offset,
    alpha: Float = 1f,
    isDark: Boolean = true,
) {
    val side = AppSize.icon.toPx()
    val color = if (isDark) Stage.onMain else Stage.text
    translate(middle.x - side / 2, middle.y - side / 2) {
        with(sign) { draw(Size(side, side), alpha, ColorFilter.tint(color)) }
    }
}

/** They go down between the parts, one pair a little after the other. */
private fun DrawScope.scissors(
    count: Int,
    cut: Float,
    sign: Painter,
) = (1 until count).forEach { line ->
    val late = (line - 1) * LATE
    val far = ((cut - late) / (1f - (count - 2) * LATE)).coerceIn(0f, 1f)
    if (far == 0f) return@forEach
    val end = Offset(size.width * line / count, size.height * far)
    drawLine(Stage.main, end.copy(y = 0f), end, Space.hair.toPx())
    if (far < 1f) rotate(QUARTER, end) { sign(sign, end, isDark = false) }
}

private const val LATE = 0.12f
private const val QUARTER = 90f
