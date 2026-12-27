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
    atMs: Long,
    actions: SplitActions,
    scale: ContentScale,
) = Picture(job.video.uri to atMs, R.drawable.ic_movie, Modifier.fillMaxSize(), scale) {
    actions.frame(job.video.uri, atMs)
}
