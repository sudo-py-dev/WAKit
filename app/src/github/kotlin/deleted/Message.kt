package com.wakit.app.deleted

import android.app.Notification
import androidx.core.app.NotificationCompat

/** One message, as the notification shows it. [chat] stays the same when the name of the chat changes. */
data class Message(
    val chat: String,
    val chatName: String,
    val sender: String,
    val at: Long,
    val text: String,
)

/** [now] is the new text, when the message was changed and not deleted. Not [isSure]: it may only have been read. */
data class Deleted(
    val message: Message,
    val now: String?,
    val isSure: Boolean = true,
)

/** What WhatsApp writes in place of a deleted message. In another language the new text is shown as it is. */
private val GONE =
    listOf("This message was deleted", "הודעה זו נמחקה", "ההודעה נמחקה", "ההודעה הזו נמחקה", "ההודעה הזאת נמחקה")

internal fun isGone(text: String) = GONE.any { text.contains(it, ignoreCase = true) }

/** "Family (3 messages)" is the same chat as "Family". */
private val COUNT = Regex("""\s*\(\d+[^)]*\)$""")

/** The same for all that WhatsApp shows of one chat. [name] is only for a phone that tells nothing better. */
fun chatOf(
    app: String,
    tag: String?,
    notification: Notification,
    name: String = "",
) = "$app ${notification.shortcutId ?: tag ?: name}"

/** The messages of a chat's notification. Your own are left out. Empty for calls, backups and all else. */
fun messagesIn(
    app: String,
    tag: String?,
    notification: Notification,
): List<Message> {
    if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return emptyList()
    val style =
        NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification) ?: return emptyList()
    val group = style.conversationTitle?.toString()?.replace(COUNT, "")
    return style.messages.mapNotNull {
        val sender = it.person?.name?.toString() ?: return@mapNotNull null
        val text =
            it.text
                ?.toString()
                .orEmpty()
                .ifBlank { return@mapNotNull null }
        val name = group ?: sender
        Message(chatOf(app, tag, notification, name), name, sender, it.timestamp, text)
    }
}

/**
 * The messages that were replaced, where WhatsApp keeps the time and the sender and writes another text there,
 * and those that went away while the others stayed.
 * [seen]: what was read before in this chat. [last]: what its notification showed the last time.
 */
fun replaced(
    seen: List<Message>,
    last: List<Message>,
    now: List<Message>,
): List<Deleted> {
    val before = seen.groupBy { it.at to it.sender }
    val byTime =
        now.groupBy { it.at to it.sender }.flatMap { (key, shown) ->
            val old = before[key].orEmpty()
            val texts = shown.map { it.text }
            val new = texts.filter { text -> old.none { it.text == text } }
            // Several messages can come in one moment. Only when a new text is there, an old one went away
            if (new.isEmpty()) return@flatMap emptyList()
            old.filter { it.text !in texts && !isGone(it.text) }.take(new.size).map { Deleted(it, changeIn(new)) }
        }
    if (byTime.isNotEmpty()) return byTime
    // Should WhatsApp give it a new time: exactly one message went away, and "deleted" came
    val hasNewGone = now.any { isGone(it.text) && it !in seen }
    val away = last.filter { it !in now && !isGone(it.text) }
    if (hasNewGone && away.size == 1) return listOf(Deleted(away.single(), null))
    // A full notification loses its oldest. So only one that is newer than a message that stayed was deleted
    val oldest = now.filter { it in last }.minOfOrNull { it.at } ?: return emptyList()
    // Another text at its time means that it was found before
    val times = now.map { it.at to it.sender }.toSet()
    return away.filter { it.at > oldest && (it.at to it.sender) !in times }.map { Deleted(it, null) }
}

private fun changeIn(new: List<String>) = new.last().takeUnless(::isGone)
