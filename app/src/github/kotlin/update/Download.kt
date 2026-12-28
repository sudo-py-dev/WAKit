package com.wakit.app.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.os.Build
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URI

private const val MOST_BYTES = 200_000_000L

/** A file that comes from the internet. */
class Download(
    val size: Long,
    private val from: InputStream,
    private val onClose: () -> Unit = {},
) : Closeable {
    /** Tells each new percent. A file that ends too early is an error, not a short file. */
    suspend fun copyTo(
        to: OutputStream,
        onPercent: (Int) -> Unit,
    ) {
        val work = currentCoroutineContext()
        val some = ByteArray(DEFAULT_BUFFER_SIZE * 8)
        val done =
            generateSequence { from.read(some).takeIf { it >= 0 } }.fold(0L) { before, count ->
                work.ensureActive()
                to.write(some, 0, count)
                val now = before + count
                if (now > size) throw IOException("More than it said")
                if (now * 100 / size > before * 100 / size) onPercent((now * 100 / size).toInt())
                now
            }
        if (done != size) throw IOException("It ended after $done of $size")
    }

    override fun close() {
        from.close()
        onClose()
    }
}

/** Only our own page, and only with https. */
internal fun openDownload(release: Release): Download {
    val connection = URI(release.download).toURL().openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = WAIT_MS
        connection.readTimeout = WAIT_MS
        connection.setRequestProperty("User-Agent", "WAKit") // or Android sends the name of the phone
        val code = connection.responseCode
        val size = connection.contentLengthLong
        if (code != HttpURLConnection.HTTP_OK || size !in 1..MOST_BYTES) throw IOException("GitHub said $code, $size")
        Download(size, connection.inputStream, connection::disconnect)
    } catch (e: IOException) {
        connection.disconnect()
        throw e
    }
}

internal val Context.answerAction get() = "$packageName.UPDATE"

/** Android writes its answer into it, so it has to be changeable. Only this app can hear it. */
internal fun Context.answerTo(session: Int): IntentSender =
    PendingIntent
        .getBroadcast(
            this,
            session,
            Intent(answerAction).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0,
        ).intentSender
