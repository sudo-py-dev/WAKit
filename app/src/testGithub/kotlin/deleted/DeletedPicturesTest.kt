package com.wakit.app.deleted

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.res.stringResource
import com.wakit.app.LockRow
import com.wakit.app.R
import com.wakit.app.secure.AppLock
import com.wakit.app.secure.LockGate
import com.wakit.app.ui.Look
import com.wakit.app.ui.Pictures
import org.junit.Test

class DeletedPicturesTest(
    look: Look,
) : Pictures(look) {
    private val now = System.currentTimeMillis()

    private fun message(
        chat: String,
        sender: String,
        text: String,
        hours: Int,
    ) = Message(chat, chat, sender, now - hours * 3_600_000L, text)

    private val some =
        listOf(
            Deleted(message("Dana", "Dana", "See you at 8, do not tell Omer", 0), null),
            Deleted(message("Dana", "Dana", "Can you call me?", 25), null),
            Deleted(
                message("Family", "Omer", "A long message that goes over some lines, because people write long.", 24),
                null,
            ),
            Deleted(message("Work", "Noa", "The meeting is at 9", 100), "The meeting is at 10"),
            Deleted(message("+972 50 000 0000", "+972 50 000 0000", "Test", 200), null, isSure = false),
        )
    private val others =
        listOf(
            message("Noa", "Noa", "Good morning", 1),
            message("Family", "Mom", "Who is coming on Friday?", 26),
            message("Family", "Omer", "Me", 23),
        )
    private val kept = Kept(some, some.map { it.message } + others)

    @Test fun mutedChatIsExplained() =
        draw("deleted-1-off") {
            DeletedScreen(false, Kept(emptyList(), emptyList()), DeletedActions())
        }

    @Test fun none() = draw("deleted-2-none") { DeletedScreen(true, Kept(emptyList(), emptyList()), DeletedActions()) }

    @Test fun some() = draw("deleted-3-chats") { DeletedScreen(true, kept, DeletedActions()) }

    @Test fun all() = draw("deleted-4-all") { DeletedScreen(true, kept, DeletedActions(), Looking(withAll = true)) }

    @Test fun notFound() =
        draw("deleted-5-not-found") { DeletedScreen(true, kept, DeletedActions(), Looking(query = "Pizza")) }

    private fun chat(
        name: String,
        chat: String,
    ) = draw(name) { ChatPage(kept.chats(withAll = true).first { it.name == chat }, null) {} }

    @Test fun oneChat() = chat("deleted-6-one", "Dana")

    @Test fun group() = chat("deleted-7-group", "Family")

    @Test fun changed() = chat("deleted-8-changed", "Work")

    @Test fun maybe() = chat("deleted-9-maybe", "+972 50 000 0000")

    @Test fun blocked() = draw("dialog-7-blocked") { BlockedDialog({}, {}) }

    @Test fun locked() =
        draw("deleted-8-locked") {
            LockGate(AppLock(), stringResource(R.string.deleted_messages), {}, {}) {}
        }

    @Test fun lockRow() =
        draw("deleted-9-lock-row") {
            Column {
                LockRow(isOn = true, canLock = true) {}
                LockRow(isOn = false, canLock = false) {}
            }
        }
}
