package com.wakit.app.quick

import android.graphics.Bitmap
import com.wakit.app.status.FoundStatuses
import com.wakit.app.status.Status
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.IOException

/** What the widget says. [waiting] is null without WhatsApp's folder, and [picture] is the newest status. */
data class News(
    val waiting: Int?,
    val picture: Bitmap? = null,
)

/** The statuses that are not saved yet, as they are now. */
class StatusNews(
    private val find: () -> FoundStatuses?,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val picture: suspend (Status) -> Bitmap?,
) {
    private val _now = MutableStateFlow(News(waiting = null))
    val now = _now.asStateFlow()

    suspend fun look() {
        val found =
            withContext(io) {
                try {
                    find()
                } catch (_: IOException) {
                    null
                } catch (_: SecurityException) {
                    null // the person took the access back
                }
            }
        val waiting = found?.new?.filter { !it.isSaved }
        _now.value = News(waiting?.size, waiting?.firstOrNull()?.let { picture(it) })
    }
}
