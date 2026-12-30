package com.wakit.app.quick

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.wakit.app.R
import com.wakit.app.Screen
import com.wakit.app.WakitApp
import com.wakit.app.settings.inLanguage
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Stage

private val TINY = DpSize(48.dp, 48.dp)
private val ROW = DpSize(170.dp, 48.dp)
private val MIDDLE = DpSize(230.dp, 80.dp)
private val WIDE = DpSize(230.dp, 124.dp)

/** The newest status in its ring, and how many wait. A press opens Status saver. */
class StatusWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(TINY, ROW, MIDDLE, WIDE))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val app = context.applicationContext as WakitApp
        app.statusNews.look()
        val words = context.inLanguage(app.settings.state.value.language)
        provideContent {
            val news by app.statusNews.now.collectAsState()
            Content(news, words)
        }
    }
}

@Composable
internal fun Content(
    news: News,
    words: Context,
) {
    val size = LocalSize.current
    val whole =
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(R.drawable.widget_back))
            .clickable(actionStartActivity(jumpTo(words, Screen.STATUS)))
    if (size.width < ROW.width) {
        val number = remember(news) { statusRing(words, news, withNumber = true) }
        return Box(whole.padding(Space.s), Alignment.Center) {
            Image(ImageProvider(number), spoken(news, words), GlanceModifier.fillMaxSize())
        }
    }
    val ring = remember(news) { statusRing(words, news, withNumber = false) }
    val lines = Lines.entries.last { size.height >= it.from }
    Row(whole.padding(horizontal = Space.m, vertical = Space.xs), verticalAlignment = Alignment.CenterVertically) {
        Image(ImageProvider(ring), null, GlanceModifier.size(lines.ring))
        Spacer(GlanceModifier.width(Space.m))
        Column(GlanceModifier.defaultWeight()) { Words(news, words, lines) }
    }
}

/** What fits, for a widget that is so high. */
private enum class Lines(
    val from: Dp,
    val ring: Dp,
) {
    ONE(0.dp, Size.badge),
    TWO(MIDDLE.height, Size.hero),
    WITH_BUTTON(WIDE.height, Size.tile),
}

@Composable
private fun Words(
    news: News,
    words: Context,
    lines: Lines,
) {
    val waiting = news.waiting
    val (title, about) =
        when {
            waiting == null -> words.getString(R.string.status_saver) to words.getString(R.string.widget_no_folder)
            waiting == 0 -> words.getString(R.string.widget_none) to words.getString(R.string.widget_none_about)
            else -> "$waiting" to words.resources.getQuantityString(R.plurals.waiting_about, waiting)
        }
    val hasNumber = waiting != null && waiting > 0
    val white = ColorProvider(Stage.text)
    if (lines == Lines.ONE && hasNumber) {
        return Text("$title $about", style = TextStyle(white, 16.sp, FontWeight.Bold), maxLines = 1)
    }
    val high = if (hasNumber) 28.sp else 16.sp
    Text(title, style = TextStyle(white, high, FontWeight.Bold), maxLines = 1)
    Text(about, style = TextStyle(white, 14.sp), maxLines = if (lines == Lines.ONE) 1 else 2)
    if (lines == Lines.WITH_BUTTON && waiting != 0) {
        Spacer(GlanceModifier.height(Space.s))
        See(words.getString(if (hasNumber) R.string.see_them else R.string.open))
    }
}

/** It looks like a button, and the whole widget is one. */
@Composable
private fun See(text: String) =
    Row(
        GlanceModifier.fillMaxWidth().height(Size.playSmall).background(ImageProvider(R.drawable.widget_button)),
        Alignment.CenterHorizontally,
        Alignment.CenterVertically,
    ) {
        val dark = ColorProvider(Stage.onMain)
        Image(
            ImageProvider(R.drawable.ic_photo_library),
            null,
            GlanceModifier.size(Size.iconSmall),
            colorFilter = ColorFilter.tint(dark),
        )
        Spacer(GlanceModifier.width(Space.s))
        Text(text, style = TextStyle(dark, 14.sp, FontWeight.Medium), maxLines = 1)
    }

private fun spoken(
    news: News,
    words: Context,
): String {
    val name = words.getString(R.string.status_saver)
    val waiting = news.waiting ?: return name
    return "$name, " + words.resources.getQuantityString(R.plurals.not_saved_yet, waiting, waiting)
}
