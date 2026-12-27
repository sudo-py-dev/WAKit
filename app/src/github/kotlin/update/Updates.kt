package com.wakit.app.update

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.wakit.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.TimeUnit

private const val LATEST = "https://api.github.com/repos/sudo-py-dev/WAKit/releases/latest"
private const val WAIT_MS = 10_000
private const val MOST_LETTERS = 200_000
private val EACH = TimeUnit.DAYS.toMillis(1)

enum class Answer { NONE, LOOKING, NEWEST, FAILED }

/** [newer] is a version that is newer than this app. [isHidden]: the person pressed "Later". */
data class UpdateState(
    val isOn: Boolean = true,
    val newer: Release? = null,
    val isHidden: Boolean = false,
    val answer: Answer = Answer.NONE,
)

/** Asks GitHub for the number of the newest version, and nothing else. It never installs. */
class Updates(
    private val saved: SharedPreferences,
    private val current: String,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
    private val ask: suspend () -> String?,
) {
    private val _state = MutableStateFlow(read())
    val state = _state.asStateFlow()

    /** At most once a day. A new install waits a day too: it is the newest already. */
    fun lookIfDue() {
        if (!state.value.isOn) return
        if (!saved.contains(LAST)) return saved.edit { putLong(LAST, now()) }
        if (now() - saved.getLong(LAST, 0) !in 0..<EACH) look()
    }

    fun look() {
        if (state.value.answer == Answer.LOOKING) return
        _state.update { it.copy(answer = Answer.LOOKING) }
        scope.launch {
            val found =
                try {
                    Result.success(ask())
                } catch (_: IOException) {
                    // No internet. It asks again the next time
                    return@launch _state.update { it.copy(answer = Answer.FAILED) }
                }
            val release = found.getOrNull()?.let(::releaseIn)
            saved.edit {
                putLong(LAST, now())
                putString(VERSION, release?.version)
                putString(NEWS, release?.news)
            }
            _state.value = read().copy(answer = Answer.NEWEST)
        }
    }

    fun turn(isOn: Boolean) {
        saved.edit { putBoolean(ON, isOn) }
        _state.update { it.copy(isOn = isOn) }
    }

    /** Until the next version. */
    fun later() {
        saved.edit { putString(HIDDEN, state.value.newer?.version) }
        _state.update { it.copy(isHidden = true) }
    }

    private fun read(): UpdateState {
        val version = saved.getString(VERSION, null)?.takeIf { isNewer(it, current) }
        return UpdateState(
            isOn = saved.getBoolean(ON, true),
            newer = version?.let { Release(it, saved.getString(NEWS, null).orEmpty()) },
            isHidden = version != null && version == saved.getString(HIDDEN, null),
        )
    }

    companion object {
        private const val ON = "on"
        private const val LAST = "last"
        private const val VERSION = "version"
        private const val NEWS = "news"
        private const val HIDDEN = "hidden"

        @Volatile
        private var only: Updates? = null // why: the first screen and Settings show the same answer

        fun of(context: Context): Updates =
            only ?: synchronized(this) {
                only ?: Updates(
                    context.applicationContext.getSharedPreferences("updates", Context.MODE_PRIVATE),
                    BuildConfig.VERSION_NAME,
                    MainScope(),
                    ask = { withContext(Dispatchers.IO) { latest() } },
                ).also { only = it }
            }
    }
}

/** Null when there is no version yet. */
private fun latest(): String? {
    val connection = URI(LATEST).toURL().openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = WAIT_MS
        connection.readTimeout = WAIT_MS
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "WAKit") // or Android sends the name of the phone
        when (connection.responseCode) {
            HttpURLConnection.HTTP_OK -> connection.inputStream.reader().use { it.readAtMost(MOST_LETTERS) }
            HttpURLConnection.HTTP_NOT_FOUND -> null
            else -> throw IOException("GitHub said ${connection.responseCode}")
        }
    } finally {
        connection.disconnect()
    }
}

private fun java.io.Reader.readAtMost(letters: Int): String =
    buildString {
        val some = CharArray(DEFAULT_BUFFER_SIZE)
        while (length < letters) {
            val count = read(some)
            if (count < 0) break
            append(some, 0, count)
        }
    }
