package com.wakit.app.deleted

import org.junit.Assert.assertEquals
import org.junit.Test

class ReplacedTest {
    private fun message(
        text: String,
        at: Long,
        sender: String = "Dana",
    ) = Message("chat", "Dana", sender, at, text)

    private val hello = message("Hello", 1)
    private val secret = message("Secret", 2)

    private fun look(
        before: List<Message>,
        now: List<Message>,
    ) = replaced(before, before, now).map { it.message.text to it.now }

    @Test
    fun `a deleted message is found by its time`() {
        val gone = message("🚫 This message was deleted", 2)
        assertEquals(listOf("Secret" to null), look(listOf(hello, secret), listOf(hello, gone)))
        assertEquals("only once", emptyList<Any>(), look(listOf(hello, secret, gone), listOf(hello, gone)))
    }

    @Test
    fun `it is found when WhatsApp gives it a new time`() =
        assertEquals(listOf("Secret" to null), look(listOf(hello, secret), listOf(hello, message("הודעה זו נמחקה", 9))))

    @Test
    fun `it is found when WhatsApp takes it away and leaves the others`() {
        assertEquals(listOf("Secret" to null), look(listOf(hello, secret), listOf(hello)))
        assertEquals(listOf("Secret" to null), look(listOf(hello, secret), listOf(hello, message("New", 3))))
    }

    @Test
    fun `a changed message says to what`() =
        assertEquals(listOf("Secret" to "Better"), look(listOf(secret), listOf(message("Better", 2))))

    @Test
    fun `new messages, and old ones that leave the notification, are not deleted`() {
        assertEquals(emptyList<Any>(), look(listOf(hello), listOf(hello, secret)))
        assertEquals(emptyList<Any>(), look(listOf(hello, secret), listOf(secret)))
        assertEquals(emptyList<Any>(), look(listOf(hello, secret), listOf(secret, message("New", 3))))
        assertEquals(emptyList<Any>(), look(listOf(hello), listOf(message("At the same moment", 1, "Omer"))))
    }

    @Test
    fun `two messages of one moment are not mixed`() {
        val other = message("Other", 2)
        val gone = message("This message was deleted", 2)
        assertEquals(listOf("Secret" to null), look(listOf(secret, other), listOf(gone, other)))
    }
}
