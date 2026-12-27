package com.wakit.app.deleted

import android.app.Notification
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class MessageStoreTest {
    private val app = RuntimeEnvironment.getApplication()
    private var time = TimeUnit.DAYS.toMillis(1_000) // why: the test moves the clock
    private val store = MessageStore(app) { time }

    @After
    fun close() = store.close()

    private fun notification(
        vararg texts: Pair<String, Long>,
        group: String? = null,
    ): Notification {
        val me = Person.Builder().setName("Me").build()
        val dana = Person.Builder().setName("Dana").build()
        val style =
            NotificationCompat
                .MessagingStyle(
                    me,
                ).setConversationTitle(group)
                .setGroupConversation(group != null)
        texts.forEach { (text, at) -> style.addMessage(text, at, dana) }
        style.addMessage("My own answer", 1, null as Person?)
        return NotificationCompat
            .Builder(app, "chats")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setStyle(style)
            .build()
    }

    private fun show(vararg texts: Pair<String, Long>) =
        store.add(messagesIn("com.whatsapp", "1", notification(*texts)))

    @Test
    fun `the text stays after the message was deleted, also when the app was closed`() {
        show("Secret" to time)
        val again = MessageStore(app) { time }
        again.add(messagesIn("com.whatsapp", "1", notification("This message was deleted" to time)))
        assertEquals(listOf("Secret"), again.deleted.value?.map { it.message.text })
        again.close()
    }

    @Test
    fun `the name of a group has no count, and your own messages are left out`() {
        val message = messagesIn("a", "1", notification("Hi" to 5, group = "Family (3 messages)")).single()
        assertEquals("Family", message.chatName)
        assertEquals("Dana", message.sender)
    }

    @Test
    fun `other notifications have no messages`() {
        val plain = NotificationCompat.Builder(app, "x").setContentTitle("Backup").build()
        assertEquals(emptyList<Message>(), messagesIn("com.whatsapp", null, plain))
    }

    @Test
    fun `after 30 days it is gone, and Delete all takes everything at once`() {
        show("Secret" to time)
        show("This message was deleted" to time)
        time += TimeUnit.DAYS.toMillis(29)
        store.look()
        assertEquals(1, store.deleted.value?.size)
        time += TimeUnit.DAYS.toMillis(2)
        store.look()
        assertEquals(0, store.deleted.value?.size)
        show("Second" to time)
        show("This message was deleted" to time)
        store.clear()
        assertEquals(emptyList<Deleted>(), store.deleted.value)
    }

    @Test
    fun `it is never in a backup, and off before the person turns it on`() {
        show("Secret" to time)
        assertTrue(app.noBackupFilesDir.resolve("messages.db").isFile)
        assertFalse(MessageAccess.isOn(app))
    }
}
