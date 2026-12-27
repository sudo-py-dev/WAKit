package com.wakit.app.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.wakit.app.share.WhatsApp
import com.wakit.app.split.Quality
import com.wakit.app.ui.theme.Appearance
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsStoreTest {
    @get:Rule val temporary = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val file by lazy {
        PreferenceDataStoreFactory.create(scope = scope) { temporary.root.resolve("test.preferences_pb") }
    }

    @After
    fun close() = scope.cancel()

    @Test
    fun `at first each part is 60 seconds in 720p`() {
        val settings = SettingsStore(file, scope).state.value
        assertEquals(60, settings.partSeconds)
        assertEquals(Quality.P720, settings.quality)
        assertEquals(null, settings.sendWith)
    }

    @Test
    fun `every choice is kept`() =
        runBlocking {
            val store = SettingsStore(file, scope)
            store.setPartSeconds(90).join()
            store.setQuality(Quality.ORIGINAL).join()
            store.setAppearance(Appearance.DARK).join()
            store.setSendWith(WhatsApp.BUSINESS).join()
            val wanted = Settings(Appearance.DARK, "", 90, Quality.ORIGINAL, WhatsApp.BUSINESS)
            assertEquals(wanted, SettingsStore(file, scope).state.value)
            store.setSendWith(null).join()
            assertEquals(null, store.state.first { it.sendWith == null }.sendWith)
        }

    @Test
    fun `a value from another version is the first one`() =
        runBlocking {
            file.edit {
                it[intPreferencesKey("partSeconds")] = 0
                it[stringPreferencesKey("quality")] = "P8000"
            }
            assertEquals(Settings(), SettingsStore(file, scope).state.value)
        }
}
