package com.wakit.app.split

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import com.wakit.app.R
import com.wakit.app.ui.CheckMark
import com.wakit.app.ui.SMALLEST
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Stage
import com.wakit.app.ui.theme.StageColors
import kotlin.math.abs

/** How wide a part is for its height, as a status on a phone. */
private const val SHAPE = 0.62f

/** So many parts look out behind the first one. */
private const val BEHIND = 3

/** With many parts, one strong swipe goes further. */
private const val FAR = 10

private const val SMALLER = 0.08f
private const val PALER = 0.2f
private const val TURN = 6f
private const val LATE = 3f

/** All parts on a pile. A swipe takes the first one away. While it works, the part that is made is on top. */
@Composable
internal fun Deck(
    job: SplitJob,
    state: SplitState,
    actions: SplitActions,
) = BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.Center) {
    val pager = rememberPagerState { job.parts.size }
    val making = (state.work as? Work.Making)?.part
    LaunchedEffect(making) { if (making != null) pager.animateScrollToPage(making - 1) }

    val looksOut = Size.peek * minOf(BEHIND, job.parts.size - 1)
    val wide = minOf(minHeight * SHAPE, maxWidth - looksOut)
    val before = (maxWidth - wide - looksOut) / 2
    HorizontalPager(
        pager,
        // Over the margins, so a part leaves at the edge of the screen
        Modifier.requiredWidth(maxWidth + Space.l * 2).height(wide / SHAPE),
        contentPadding = PaddingValues(start = Space.l + before, end = maxWidth - wide - before + Space.l),
        pageSize = PageSize.Fixed(wide),
        beyondViewportPageCount = BEHIND,
        flingBehavior = PagerDefaults.flingBehavior(pager, PagerSnapDistance.atMost(FAR)),
    ) { page ->
        val part = job.parts[page]
        val behind = { page - pager.currentPage - pager.currentPageOffsetFraction }
        PartCard(job, part, state, actions, behind, Modifier.zIndex(-page.toFloat()).onPile(behind, wide))
    }
}

/** Behind the first one a part is a little further, smaller and paler. The first one turns away with the finger. */
@Composable
private fun Modifier.onPile(
    place: () -> Float,
    wide: Dp,
): Modifier {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val way = if (isRtl) -1 else 1
    return graphicsLayer {
        val behind = place()
        if (behind > 0) {
            translationX = -behind * (wide - Size.peek).toPx() * way
            transformOrigin = TransformOrigin(if (isRtl) 0f else 1f, 0.5f)
            scaleX = (1 - SMALLER * behind).coerceAtLeast(0f)
            scaleY = scaleX
            alpha = (BEHIND + 1 - behind).coerceIn(0f, 1f)
        } else {
            rotationZ = behind * TURN * way
            // Whole for most of the way, so the next part does not shine through
            alpha = ((1 + behind) * LATE).coerceIn(0f, 1f)
        }
    }
}

@Composable
private fun PartCard(
    job: SplitJob,
    part: Part,
    state: SplitState,
    actions: SplitActions,
    behind: () -> Float,
    modifier: Modifier,
) {
    val page = MaterialTheme.colorScheme.background
    StageColors {
        val length = DateUtils.formatElapsedTime(part.lengthMs / 1_000)
        val name = stringResource(R.string.part_name, part.number, length)
        val isDone = part.number in state.done
        val spoken = if (isDone) "$name, ${stringResource(R.string.part_ready)}" else name
        val isMaking = (state.work as? Work.Making)?.part == part.number
        Box(
            modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(Corner.card))
                .background(Stage.back)
                .drawWithContent {
                    drawContent()
                    drawRect(page, alpha = (PALER * behind()).coerceIn(0f, PALER * BEHIND))
                }.clearAndSetSemantics { contentDescription = spoken },
        ) {
            Frame(job, part, state.hasVideo, actions, ContentScale.Crop)
            Column(Modifier.fillMaxSize(), Arrangement.SpaceBetween) {
                // As in a status: what came before is full
                Box(Modifier.background(Stage.head).padding(Space.m)) {
                    PartLines(job.parts) {
                        when {
                            it.number < part.number -> 1f
                            it.number > part.number -> 0f
                            else -> if (isMaking) state.made(it) else 1f
                        }
                    }
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Stage.foot)
                        // Only the part on top has words, so words never mix
                        .graphicsLayer { alpha = (1 - 2 * abs(behind())).coerceAtLeast(0f) }
                        .padding(Space.m, Space.xl, Space.m, Space.m),
                ) {
                    Text(
                        stringResource(R.string.part_of, part.number, job.parts.size),
                        color = Stage.text,
                        autoSize = TextAutoSize.StepBased(SMALLEST, MaterialTheme.typography.titleMedium.fontSize),
                        maxLines = 1,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(length, color = Stage.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (isDone) CheckMark(Modifier.align(Alignment.TopEnd).padding(top = Space.m))
        }
    }
}
