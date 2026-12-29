package com.wakit.app.ui.theme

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
    val control = 12.dp
    val card = 16.dp
    val sheet = 28.dp
}

/** All in steps of 4. What can be pressed is never under [touchMin], also when it looks smaller. */
object Size {
    val touchMin = 48.dp

    /** What a choice looks like, so it is softer than a button. */
    val choice = 40.dp
    val choiceWithIcon = 88.dp
    val mainButton = 56.dp
    val bigCard = 96.dp

    val iconSmall = 20.dp
    val icon = 24.dp
    val badge = 40.dp
    val thumb = 56.dp
    val hero = 72.dp
    val logo = 88.dp

    val playSmall = 36.dp

    /** The small press that shows a file big, and the eye inside it. Small, so a row stays a row. */
    val eye = 28.dp
    val eyeIcon = 16.dp
    val film = 8.dp
    val bar = 12.dp
    val part = 80.dp
    val tile = 104.dp
    val preview = 112.dp
    val contentMax = 640.dp
}
