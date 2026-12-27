package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import kotlinx.coroutines.delay

@Composable
fun Centered(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = Box(modifier, Alignment.Center) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Space.xl),
        Arrangement.spacedBy(Space.l),
        Alignment.CenterHorizontally,
    ) { content() }
}

/** Nothing is here, or something went wrong. The text says what to do. */
@Composable
fun Message(
    @DrawableRes icon: Int,
    text: String,
    modifier: Modifier = Modifier,
) = Centered(modifier) {
    Icon(painterResource(icon), null, Modifier.size(Size.touchMin), MaterialTheme.colorScheme.primary)
    Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
}

/** Waits a moment first, so quick loading does not blink. */
@Composable
fun LateLoading(name: String) {
    val show by produceState(false) {
        delay(300)
        value = true
    }
    if (show) CircularProgressIndicator(Modifier.semantics { contentDescription = name })
}
