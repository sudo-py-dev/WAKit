package com.wakit.app.deleted

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatsTest {
    private fun message(
        chat: String,
        sender: String,
        at: Long,
        text: String,
        name: String = chat,
    ) = Message(chat, name, sender, at, text)

    private val old = message("dana", "Dana", 1, "Good morning", name = "Dana")
    private val gone = message("dana", "Dana C", 5, "See you at 8", name = "Dana C")
    private val family = message("family", "José", 3, "שָׁלוֹם to all", name = "Family")
    private val kept = Kept(listOf(Deleted(gone, null)), listOf(gone, family, old))

    @Test
    fun `each chat is there once, with its newest name, and the newest chat is first`() {
        assertEquals(listOf("Dana C"), kept.chats(withAll = false).map { it.name })
        val all = kept.chats(withAll = true)
        assertEquals(listOf("Dana C", "Family"), all.map { it.name })
        assertEquals("A deleted message is not there twice", listOf(gone, old), all[0].messages.map { it.message })
        assertEquals(listOf(1, 0), all.map { it.deleted })
    }

    @Test
    fun `the search finds names, senders and texts`() {
        val all = kept.chats(withAll = true)

        fun find(query: String) = all.finding(query).map { it.shown.message }
        assertEquals("In the name of the chat", listOf(family), find("FAMILY"))
        assertEquals("Without the accent", listOf(family), find("jose"))
        assertEquals("Without the vowel signs", listOf(family), find("שלום"))
        assertEquals("The message itself, not the newest", listOf(old), find("morning "))
        assertEquals("Nothing typed shows all", listOf(gone, family), find(""))
        assertEquals(emptyList<Message>(), find("nobody"))
    }
}
