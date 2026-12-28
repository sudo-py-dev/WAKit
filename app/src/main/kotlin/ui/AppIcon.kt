package com.wakit.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.wakit.app.R

/** The launcher icon. Its drawing is made for a mask, so only the middle two thirds are shown. */
@Composable
fun AppIcon(size: Dp) =
    Box(
        Modifier.size(size).clip(RoundedCornerShape(ROUND)).background(colorResource(R.color.icon)),
        Alignment.Center,
    ) {
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(size * 1.5f))
    }

private const val ROUND = 30 // percent, so it looks the same in every size
