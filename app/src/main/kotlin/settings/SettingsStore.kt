package com.wakit.app.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.wakit.app.clean.JUNK_MONTHS
import com.wakit.app.share.WhatsApp
import com.wakit.app.split.PART_SECONDS
import com.wakit.app.split.Quality
import com.wakit.app.ui.theme.Appearance
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException

data class Settings(
    val appearance: Appearance = Appearance.SYSTEM,
    /** A language code, or empty for the language of the phone. Android 13 and newer keep it themselves. */
    val language: String = "",
    val partSeconds: Int = 60,
    val quality: Quality = Quality.P720,
    /** Null means: ask each time. */
    val sendWith: WhatsApp? = null,
    val junkMonths: Int = 3,
    /** Videos are looked at too, through some pictures of each. On unless the person turns it off. */
    val junkVideos: Boolean = true,
    /** Deleted messages open only with the finger, the face or the PIN of the phone. */
    val lockMessages: Boolean = false,
)

class SettingsStore(
    private val store: DataStore<Preferences>,
    private val scope: CoroutineScope,
) {
    private val saved = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map(::read)

    // why: the first screen needs the theme and language at once, or it would blink. The file is tiny
    val state: StateFlow<Settings> = saved.stateIn(scope, SharingStarted.Eagerly, runBlocking { saved.first() })

    fun setAppearance(value: Appearance) = change { it[APPEARANCE] = value.name }

    fun setLanguage(value: String) = change { it[LANGUAGE] = value }

    fun setPartSeconds(value: Int) = change { it[PART] = value }

    fun setQuality(value: Quality) = change { it[QUALITY] = value.name }

    fun setSendWith(value: WhatsApp?) = change { it[SEND_WITH] = value?.name.orEmpty() }

    fun setJunkMonths(value: Int) = change { it[JUNK] = value }

    fun setJunkVideos(value: Boolean) = change { it[VIDEOS] = value }

    fun setLockMessages(value: Boolean) = change { it[LOCK] = value }

    private fun change(edit: (MutablePreferences) -> Unit) =
        scope.launch {
            try {
                store.edit(edit)
            } catch (_: IOException) {
                // a full phone. The old choice stays, and the screen shows it
            }
        }

    private fun read(saved: Preferences): Settings {
        val first = Settings()
        return Settings(
            appearance = Appearance.entries.find { it.name == saved[APPEARANCE] } ?: first.appearance,
            language = saved[LANGUAGE] ?: first.language,
            partSeconds = saved[PART]?.takeIf { it in PART_SECONDS } ?: first.partSeconds,
            quality = Quality.entries.find { it.name == saved[QUALITY] } ?: first.quality,
            sendWith = WhatsApp.entries.find { it.name == saved[SEND_WITH] },
            junkMonths = saved[JUNK]?.takeIf { it in JUNK_MONTHS } ?: first.junkMonths,
            junkVideos = saved[VIDEOS] ?: first.junkVideos,
            lockMessages = saved[LOCK] ?: first.lockMessages,
        )
    }

    private companion object {
        val APPEARANCE = stringPreferencesKey("appearance")
        val LANGUAGE = stringPreferencesKey("language")
        val PART = intPreferencesKey("partSeconds")
        val QUALITY = stringPreferencesKey("quality")
        val JUNK = intPreferencesKey("junkMonths")
        val VIDEOS = booleanPreferencesKey("junkVideos")
        val LOCK = booleanPreferencesKey("lockMessages")
        val SEND_WITH = stringPreferencesKey("sendWith")
    }
}
