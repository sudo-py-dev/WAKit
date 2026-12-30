package com.wakit.app.ui.theme

import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.dp

object Space {
    val none = 0.dp

    /** Between the rows of one group. */
    val hair = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object Corner {
    val small = 8.dp
    val picture = 12.dp
    val card = 24.dp
    val stage = 32.dp

    /** Buttons, chips and fields: half as round as they are high, so their ends are round. */
    val control = 28.dp
    val sheet = 28.dp
}

/** All in steps of 4. What can be pressed is never under [touchMin], also when it looks smaller. */
object Size {
    val touchMin = 48.dp

    /** What a choice looks like, so it is softer than a button. */
    val choice = 40.dp
    val choiceWithIcon = 88.dp
    val mainButton = 56.dp

    /** The least that the first screen gives to the last video. */
    val stageMin = 296.dp

    /** The same when its parts are shown, so the cards are not too small. */
    val stageParts = 420.dp
    val stageSign = 136.dp
    val deckMin = 176.dp
    val deckMinBigText = 288.dp

    /** How far each part of the deck looks out behind the one before it. */
    val peek = 28.dp

    val iconSmall = 20.dp
    val icon = 24.dp
    val badge = 40.dp
    val thumb = 56.dp
    val hero = 72.dp
    val logo = 88.dp

    val playSmall = 36.dp
    val iconTiny = 16.dp
    val line = 4.dp
    val bar = 12.dp
    val bigBar = 20.dp
    val pile = 52.dp
    val tile = 104.dp

    /** A part as a card on the stage. Under the least there is only the picture. */
    val card = 222.dp
    val cardMin = 88.dp
    val contentMax = 640.dp
}

object Motion {
    const val SMALL_MS = 180
    const val SCREEN_MS = 260

    /** The scissors go through the video. */
    const val CUT_MS = 800

    /** The cards breathe a little, and then they lie still, so the phone can rest. */
    const val BREATHE_MS = 15_000

    /** What a finger touched, and numbers. */
    fun <T> touch() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)

    /** Big things that move over the stage. */
    fun <T> stage() = spring<T>(dampingRatio = 0.68f, stiffness = 110f)

    /** The one small reward, when something is done. */
    fun <T> done() = spring<T>(dampingRatio = 0.4f, stiffness = 300f)
}
