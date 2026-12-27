package com.wakit.app.deleted

import com.wakit.app.ui.Look
import com.wakit.app.ui.Pictures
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
        )

    @Test fun mutedChatIsExplained() = draw("deleted-1-off") { DeletedScreen(false, emptyList(), DeletedActions()) }

    @Test fun none() = draw("deleted-2-none") { DeletedScreen(true, emptyList(), DeletedActions()) }

    @Test fun some() = draw("deleted-3-some") { DeletedScreen(true, some, DeletedActions()) }

    @Test fun blocked() = draw("dialog-7-blocked") { BlockedDialog({}, {}) }
}
