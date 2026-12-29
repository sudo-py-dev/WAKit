package com.wakit.app.clean

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.core.net.toUri
import com.wakit.app.R
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.Page
import com.wakit.app.ui.Picture
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.VideoPlayer
import com.wakit.app.ui.theme.OnPicture
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import kotlinx.coroutines.delay
import java.io.IOException

/** How a file can be looked at without leaving the app. */
internal enum class PreviewKind { PICTURE, VIDEO, SOUND, PAGE, TEXT, OTHER }

private val TEXT_ENDINGS =
    listOf(".txt", ".log", ".csv", ".json", ".xml", ".md", ".html", ".htm", ".ini", ".vcf")

internal fun previewKindOf(
    mime: String,
    name: String,
): PreviewKind =
    when {
        mime.startsWith("image/") -> PreviewKind.PICTURE
        mime.startsWith("video/") -> PreviewKind.VIDEO
        mime.startsWith("audio/") -> PreviewKind.SOUND
        mime == "application/pdf" || name.endsWith(".pdf", ignoreCase = true) -> PreviewKind.PAGE
        mime.startsWith("text/") -> PreviewKind.TEXT
        TEXT_ENDINGS.any { name.endsWith(it, ignoreCase = true) } -> PreviewKind.TEXT
        else -> PreviewKind.OTHER
    }

internal val WhatsAppFile.previewKind get() = previewKindOf(mime, name)

/** The small round press on a file that shows it big. */
@Composable
internal fun PreviewButton(
    name: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) = IconButton(
    onClick,
    modifier.size(Size.playSmall).background(OnPicture.back, CircleShape),
) { Icon(painterResource(R.drawable.ic_visibility), name, Modifier.size(Size.iconSmall), OnPicture.sign) }

/**
 * One file, as big as the screen allows, without another app. A video plays here, a PDF shows its
 * first page, a text shows its start, and a sound plays. [actions] opens it in another app for the rest.
 */
@Composable
internal fun FilePreview(
    file: WhatsAppFile,
    actions: CleanActions,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var isBroken by remember(file.link) { mutableStateOf(false) }
    if (file.previewKind == PreviewKind.VIDEO && !isBroken) {
        VideoPlayer(file.link, onBroken = { isBroken = true }, onClose = onClose)
        return
    }
    Page(
        file.name,
        onBack = onClose,
        bottom = {
            SideButton(
                R.drawable.ic_open_in_new,
                stringResource(R.string.open_elsewhere),
                { actions.onOpenFile(file) },
            )
        },
    ) { modifier ->
        Column(modifier, Arrangement.spacedBy(Space.m), Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { PreviewBody(file, actions, isBroken) }
            Text(
                listOf(size(file.size), dateOf(file), file.mime).joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun PreviewBody(
    file: WhatsAppFile,
    actions: CleanActions,
    isBroken: Boolean,
) {
    when {
        isBroken -> NotShown(file)
        file.previewKind == PreviewKind.PICTURE ->
            Picture(file.link, file.kind.icon, Modifier.fillMaxSize(), ContentScale.Fit) { actions.picture(file, true) }
        file.previewKind == PreviewKind.PAGE -> PagePicture(file)
        file.previewKind == PreviewKind.TEXT -> PageText(file)
        file.previewKind == PreviewKind.SOUND -> SoundPlayer(file)
        else -> NotShown(file)
    }
}

/** What this kind of file is, when the app has no way to draw it. */
@Composable
private fun NotShown(file: WhatsAppFile) {
    Column(Arrangement.spacedBy(Space.m), Alignment.CenterHorizontally) {
        Icon(
            painterResource(file.kind.icon),
            null,
            Modifier.size(Size.hero),
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(R.string.nothing_to_preview),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** The first page of a PDF. One that cannot be read shows what kind of file it is. */
@Composable
private fun PagePicture(file: WhatsAppFile) {
    val resolver = LocalContext.current.contentResolver
    var isRead by remember(file.link) { mutableStateOf(false) }
    val page by produceState<ImageBitmap?>(null, file.link) {
        value = readFirstPage(resolver, file.link)
        isRead = true
    }
    val shown = page
    when {
        shown != null -> Image(shown, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        isRead -> NotShown(file)
        else -> CircularProgressIndicator()
    }
}

/** The start of a text file, which can be chosen and copied. */
@Composable
private fun PageText(file: WhatsAppFile) {
    val resolver = LocalContext.current.contentResolver
    var isRead by remember(file.link) { mutableStateOf(false) }
    val text by produceState<String?>(null, file.link) {
        value = readText(resolver, file.link)
        isRead = true
    }
    val shown = text
    when {
        shown != null ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                SelectionContainer { Text(shown, style = MaterialTheme.typography.bodyMedium) }
            }
        isRead -> NotShown(file)
        else -> CircularProgressIndicator()
    }
}

/** A voice note or a song, played here, with the time it is at. */
@Composable
private fun SoundPlayer(file: WhatsAppFile) {
    val context = LocalContext.current
    val player = remember(file.link) { MediaPlayer() }
    var isReady by remember(file.link) { mutableStateOf(false) }
    var isBroken by remember(file.link) { mutableStateOf(false) }
    var isPlaying by remember(file.link) { mutableStateOf(false) }
    var atMs by remember(file.link) { mutableStateOf(0) }
    var allMs by remember(file.link) { mutableStateOf(0) }
    DisposableEffect(player) {
        player.setOnPreparedListener {
            allMs = it.duration.coerceAtLeast(0)
            isReady = true
        }
        player.setOnCompletionListener {
            isPlaying = false
            atMs = 0
            it.seekTo(0)
        }
        try {
            player.setDataSource(context, file.link.toUri())
            player.prepareAsync()
        } catch (_: IOException) {
            isBroken = true
        } catch (_: RuntimeException) {
            isBroken = true // gone, or not a sound at all
        }
        onDispose { player.release() }
    }
    LaunchedEffect(isPlaying, player) {
        while (isPlaying) {
            atMs = player.currentPosition
            delay(LOOK_EACH_MS)
        }
    }
    when {
        isBroken -> NotShown(file)
        !isReady -> CircularProgressIndicator()
        else ->
            Column(Arrangement.spacedBy(Space.m), Alignment.CenterHorizontally) {
                Icon(
                    painterResource(R.drawable.ic_mic),
                    null,
                    Modifier.size(Size.hero),
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconAction(
                    if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow,
                    stringResource(if (isPlaying) R.string.pause else R.string.play),
                    Modifier,
                ) {
                    if (isPlaying) player.pause() else player.start()
                    isPlaying = !isPlaying
                }
                Text(
                    "${DateUtils.formatElapsedTime(atMs / 1_000L)} / ${DateUtils.formatElapsedTime(allMs / 1_000L)}",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
    }
}

/** The first page, drawn as wide as a phone needs, so its words can be read. */
private fun readFirstPage(
    resolver: ContentResolver,
    link: String,
): ImageBitmap? =
    try {
        resolver.openFileDescriptor(link.toUri(), "r")?.use { file ->
            PdfRenderer(file).use { pdf ->
                if (pdf.pageCount == 0) {
                    null
                } else {
                    pdf.openPage(0).use { page ->
                        val width = PAGE_PX
                        val height = (width.toLong() * page.height / page.width).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap.asImageBitmap()
                    }
                }
            }
        }
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null // not a PDF, or no access any more
    }

/** As much of a text as is worth showing at once, and never the whole of a huge one. */
private fun readText(
    resolver: ContentResolver,
    link: String,
): String? =
    try {
        resolver.openInputStream(link.toUri())?.use { stream ->
            val bytes = ByteArray(TEXT_BYTES)
            var read = 0
            while (read < bytes.size) {
                val more = stream.read(bytes, read, bytes.size - read)
                if (more <= 0) break
                read += more
            }
            String(bytes, 0, read, Charsets.UTF_8)
        }
    } catch (_: IOException) {
        null
    } catch (_: RuntimeException) {
        null
    }

@Composable
private fun dateOf(file: WhatsAppFile): String =
    DateUtils.formatDateTime(
        LocalContext.current,
        file.changed,
        DateUtils.FORMAT_NUMERIC_DATE or DateUtils.FORMAT_SHOW_YEAR,
    )

private const val PAGE_PX = 1080
private const val TEXT_BYTES = 8_000
private const val LOOK_EACH_MS = 200L
