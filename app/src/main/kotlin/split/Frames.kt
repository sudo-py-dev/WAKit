package com.wakit.app.split

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.wakit.app.R
import com.wakit.app.ui.Picture

@Composable
fun Frame(
    job: SplitJob,
    part: Part,
    hasVideo: Boolean,
    actions: SplitActions,
    scale: ContentScale,
) = Picture(Triple(job.id, part.startMs, hasVideo), R.drawable.ic_movie, Modifier.fillMaxSize(), scale) {
    actions.frame(job, part)
}
