package com.wakit.app.deleted

import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One message, and what happened to it. Null: nothing. */
data class Shown(
    val message: Message,
    val fate: Deleted?,
)

/** One chat, the newest message first. */
data class Chat(
    val id: String,
    val messages: List<Shown>,
) {
    /** A chat can get a new name. The last one is known best. */
    val name get() = messages.first().message.chatName
    val deleted get() = messages.count { it.fate != null }
    val isGroup get() = messages.any { it.message.sender != it.message.chatName }
}

/** A chat, and the message to show of it: the newest, or the newest that the search found. */
data class Found(
    val chat: Chat,
    val shown: Shown,
)

/** The chats, the one with the newest message first. */
fun Kept.chats(withAll: Boolean): List<Chat> {
    val gone = deleted.map { Shown(it.message, it) }
    val known = deleted.map { it.message }.toSet()
    val others = if (withAll) all.filter { it !in known }.map { Shown(it, null) } else emptyList()
    return (gone + others)
        .sortedByDescending { it.message.at }
        .groupBy { it.message.chat }
        .map { (id, messages) -> Chat(id, messages) }
}

/** Looks in the name of the chat, the senders and the texts. */
fun List<Chat>.finding(query: String): List<Found> {
    val words = query.trim().plain()
    return mapNotNull { chat ->
        val shown =
            if (words in chat.name.plain()) {
                chat.messages.first()
            } else {
                chat.messages.find { words in it.message.sender.plain() || words in it.message.text.plain() }
            }
        shown?.let { Found(chat, it) }
    }
}

private val SIGNS = Regex("""\p{Mn}+""")

/** Without capital letters, accents and Hebrew vowel signs, as people type. */
private fun String.plain() = Normalizer.normalize(this, Normalizer.Form.NFD).replace(SIGNS, "").lowercase()

internal fun dayOf(at: Long): LocalDate = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
