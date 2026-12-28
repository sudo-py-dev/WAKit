package com.wakit.app.update

import com.wakit.app.settings.Settings
import com.wakit.app.settings.SettingsActions
import com.wakit.app.settings.SettingsScreen
import com.wakit.app.ui.Look
import com.wakit.app.ui.Pictures
import com.wakit.app.work.Steps
import org.junit.Test

class UpdatePicturesTest(
    look: Look,
) : Pictures(look) {
    private val new =
        Release(
            "1.1.0",
            listOf("Update inside the app, with one press", "A clearer bin", "Deleted messages finds more"),
        )

    private fun dialog(
        name: String,
        getting: Getting?,
    ) = draw(name) { UpdateSheet(new, getting, UpdateActions()) }

    @Test fun ready() = dialog("sheet-8-update", null)

    @Test fun notAllowed() = dialog("sheet-9-update-allow", Getting.NotAllowed)

    @Test fun loading() = dialog("sheet-10-update-loading", Getting.Loading(Steps(42, 100)))

    @Test fun asking() = dialog("sheet-12-update-asking", Getting.Asking)

    @Test fun failed() = dialog("sheet-11-update-failed", Getting.Failed)

    private fun rows(
        name: String,
        state: UpdateState,
    ) = draw(name) {
        SettingsScreen(Settings(), "", SettingsActions(), {}, {}, {}) { UpdateRows(state, {}, {}) {} }
    }

    @Test fun newest() = rows("settings-3-newest", UpdateState(answer = Answer.NEWEST))

    @Test fun newer() = rows("settings-4-newer", UpdateState(isOn = false, newer = new))
}
