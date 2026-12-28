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
internal const val WAIT_MS = 10_000
private const val MOST_LETTERS = 200_000
private val EACH = TimeUnit.DAYS.toMillis(1)

enum class Answer { NONE, LOOKING, NEWEST, FAILED }

/** [newer] is a version that is newer than this app. [isHidden]: the person pressed "Later" or "Ignore". */
data class UpdateState(
    val isOn: Boolean = true,
    val newer: Release? = null,
    val isHidden: Boolean = false,
    val answer: Answer = Answer.NONE,
)

/** Asks GitHub for the number of the newest version, and nothing else. */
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
        _state.update { read().copy(answer = it.answer) } // "Later" may be over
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
                putString(NEWS, release?.news?.joinToString("\n"))
            }
            _state.value = read().copy(answer = Answer.NEWEST)
        }
    }

    fun turn(isOn: Boolean) {
        saved.edit { putBoolean(ON, isOn) }
        _state.update { it.copy(isOn = isOn) }
    }

    /** For a day. */
    fun later() =
        hide {
            putString(LATER, it)
            putLong(LATER_AT, now())
        }

    /** Until the next version. Settings still shows this one. */
    fun ignore() = hide { putString(IGNORED, it) }

    private fun hide(save: SharedPreferences.Editor.(version: String?) -> Unit) {
        saved.edit { save(state.value.newer?.version) }
        _state.update { it.copy(isHidden = true) }
    }

    private fun read(): UpdateState {
        val version = saved.getString(VERSION, null)?.takeIf { isNewer(it, current) }
        val isLater = version == saved.getString(LATER, null) && now() - saved.getLong(LATER_AT, 0) in 0..<EACH
        return UpdateState(
            isOn = saved.getBoolean(ON, true),
            newer =
                version?.let {
                    Release(
                        it,
                        saved
                            .getString(NEWS, null)
                            .orEmpty()
                            .lines()
                            .filter(String::isNotEmpty),
                    )
                },
            isHidden = version != null && (isLater || version == saved.getString(IGNORED, null)),
        )
    }

    companion object {
        private const val ON = "on"
        private const val LAST = "last"
        private const val VERSION = "version"
        private const val NEWS = "news"
        private const val LATER = "later"
        private const val LATER_AT = "laterAt"
        private const val IGNORED = "ignored"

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
