package com.wakit.app.split

import android.util.AtomicFile
import com.wakit.app.share.WhatsApp
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID

data class Video(
    val uri: String,
    val durationMs: Long,
    val size: VideoSize,
)

/** What happens when all parts are ready. [KEEP]: nothing, they wait until the person sends or saves them. */
enum class Next { KEEP, SEND, SAVE }

/** One video and how it is split. Other settings get a new [id], so old and new parts never mix. */
data class SplitJob(
    val id: String,
    val video: Video,
    val partMs: Long,
    val quality: Quality,
    val createdAt: Long,
    val next: Next? = null,
    val target: WhatsApp? = null,
    val sent: Int = 0,
    val saved: Boolean = false,
) {
    val parts: List<Part> by lazy { planParts(video.durationMs, partMs) }
}

/** For [SplitJob.id]. */
internal fun newId() = UUID.randomUUID().toString()

/** Keeps the job on the phone, so it goes on after Android closed the app. */
class JobStore(
    folder: File,
) {
    private val file = AtomicFile(File(folder, "job.json"))

    fun load(): SplitJob? =
        try {
            JSONObject(file.readFully().decodeToString()).toJob()
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            null
        } catch (_: IllegalArgumentException) {
            // a quality or app that this version does not know
            null
        }

    fun save(job: SplitJob) {
        val out = file.startWrite()
        try {
            out.write(job.toJson().toString().toByteArray())
            file.finishWrite(out)
        } catch (e: IOException) {
            file.failWrite(out)
            throw e
        }
    }

    fun clear() = file.delete()
}

private fun SplitJob.toJson() =
    JSONObject()
        .put("id", id)
        .put("uri", video.uri)
        .put("durationMs", video.durationMs)
        .put("width", video.size.width)
        .put("height", video.size.height)
        .put("partMs", partMs)
        .put("quality", quality.name)
        .put("createdAt", createdAt)
        .put("next", next?.name)
        .put("target", target?.name)
        .put("sent", sent)
        .put("saved", saved)

private fun JSONObject.toJob() =
    SplitJob(
        id = getString("id"),
        video = Video(getString("uri"), getLong("durationMs"), VideoSize(getInt("width"), getInt("height"))),
        partMs = getLong("partMs"),
        quality = Quality.valueOf(getString("quality")),
        createdAt = getLong("createdAt"),
        next = optString("next").ifEmpty { null }?.let(Next::valueOf),
        target = optString("target").ifEmpty { null }?.let(WhatsApp::valueOf),
        sent = getInt("sent"),
        saved = getBoolean("saved"),
    )
