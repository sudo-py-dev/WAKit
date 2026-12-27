package com.wakit.app.update

import com.wakit.app.home.HomeActions
import com.wakit.app.home.HomeScreen
import com.wakit.app.settings.Settings
import com.wakit.app.settings.SettingsActions
import com.wakit.app.settings.SettingsScreen
import com.wakit.app.split.SplitState
import com.wakit.app.ui.Look
import com.wakit.app.ui.Pictures
import org.junit.Test

class UpdatePicturesTest(
    look: Look,
) : Pictures(look) {
    private val new = Release("0.1.0", "The first version for everybody, with all tools.")

    @Test fun card() = draw("home-3-update") { HomeScreen(SplitState(), HomeActions()) { UpdateCard(new, {}) {} } }

    private fun rows(
        name: String,
        state: UpdateState,
    ) = draw(name) {
        SettingsScreen(Settings(), "", SettingsActions(), {}, {}, {}) { UpdateRows(state, {}, {}) {} }
    }

    @Test fun newest() = rows("settings-3-newest", UpdateState(answer = Answer.NEWEST))

    @Test fun newer() = rows("settings-4-newer", UpdateState(isOn = false, newer = new))
}
