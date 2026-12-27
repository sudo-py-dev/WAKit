package com.wakit.app.deleted

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import com.wakit.app.ui.Look
import com.wakit.app.ui.Pictures
import com.wakit.app.ui.theme.Space
import org.junit.Test

class DeletedPicturesTest(
    look: Look,
) : Pictures(look) {
    private fun message(
        chat: String,
        sender: String,
        text: String,
    ) = Message(chat, chat, sender, 1_700_000_000_000, text)

    private val some =
        listOf(
            Deleted(message("Dana", "Dana", "See you at 8, do not tell Omer"), null),
            Deleted(
                message("Family", "Omer", "A long message that goes over some lines, because people write long."),
                null,
            ),
            Deleted(message("Work", "Noa", "The meeting is at 9"), "The meeting is at 10"),
            Deleted(message("Yossi", "Yossi", "Test"), null, isSure = false),
        )

    @Test fun mutedChatIsExplained() =
        draw("deleted-1-off") {
            DeletedScreen(false, Kept(emptyList(), emptyList()), DeletedActions())
        }

    @Test fun none() = draw("deleted-2-none") { DeletedScreen(true, Kept(emptyList(), emptyList()), DeletedActions()) }

    @Test fun some() = draw("deleted-3-some") { DeletedScreen(true, Kept(some, emptyList()), DeletedActions()) }

    @Test fun all() {
        val all = some.map { it.message } + message("Noa", "Noa", "Good morning")
        draw("deleted-4-all") { MessageLists(Kept(some, all), Modifier.padding(Space.l), startsWithAll = true) }
    }

    @Test fun blocked() = draw("dialog-7-blocked") { BlockedDialog({}, {}) }
}
