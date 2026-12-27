package com.wakit.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.R
import com.wakit.app.ui.theme.Space
import com.wakit.app.work.Steps

/** A long work that the person can stop. What is done until then stays done. */
@Composable
fun ProgressLine(
    text: String,
    steps: Steps,
    onStop: () -> Unit,
) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s), Alignment.CenterHorizontally) {
    Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    LinearProgressIndicator({ steps.done.toFloat() / steps.total }, Modifier.fillMaxWidth())
    SideButton(R.drawable.ic_close, stringResource(R.string.stop), onStop)
}
