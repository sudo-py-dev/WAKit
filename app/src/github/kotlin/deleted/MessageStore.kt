package com.wakit.app.deleted

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

private const val SEEN = "seen"
private const val DELETED = "deleted"

/** What the screen shows, the newest first. [all] is only of the last days. */
data class Kept(
    val deleted: List<Deleted>,
    val all: List<Message>,
)

/** The messages, only on this phone. The file is in the folder that Android never puts in a backup. */
class MessageStore(
    context: Context,
    private val now: () -> Long = System::currentTimeMillis,
) : SQLiteOpenHelper(context, context.noBackupFilesDir.resolve("messages.db").path, null, 2) {
    private val _kept = MutableStateFlow<Kept?>(null)

    /** Null until [look] was here. */
    val kept = _kept.asStateFlow()

    /** What each chat's notification showed the last time. */
    private val last = mutableMapOf<String, List<Message>>()

    override fun onCreate(db: SQLiteDatabase) {
        val message = "chat TEXT, name TEXT, sender TEXT, at INTEGER, text TEXT"
        db.execSQL("CREATE TABLE $SEEN ($message, UNIQUE(chat, sender, at, text))")
        db.execSQL(
            "CREATE TABLE $DELETED ($message, now TEXT, found INTEGER, sure INTEGER DEFAULT 1, UNIQUE(chat, sender, at, text))",
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        old: Int,
        new: Int,
    ) = db.execSQL("ALTER TABLE $DELETED ADD COLUMN sure INTEGER DEFAULT 1")

    /** One chat's notification, new or changed. */
    @Synchronized
    fun add(messages: List<Message>) {
        val chat = messages.firstOrNull()?.chat ?: return
        val seen =
            readableDatabase
                .query(
                    SEEN,
                    null,
                    "chat = ?",
                    arrayOf(chat),
                    null,
                    null,
                    null,
                ).use { it.all(::message) }
        val found = replaced(seen, last[chat].orEmpty(), messages)
        last[chat] = messages
        writableDatabase.transaction {
            deleteOld()
            messages.filter { it !in seen }.forEach { insertWithOnConflict(SEEN, null, it.values(), KEEP_FIRST) }
            // It is there again, so it was not deleted
            messages.forEach {
                val which = arrayOf(it.chat, it.sender, "${it.at}", it.text)
                delete(DELETED, "sure = 0 AND chat = ? AND sender = ? AND at = ? AND text = ?", which)
            }
            found.forEach { put(it) }
        }
        if (found.isNotEmpty() || isWatched()) look()
    }

    /**
     * WhatsApp took the notification of this [chat] away. With several messages in it they were read, because a
     * deleted one leaves the others there. With one, nobody can tell.
     */
    @Synchronized
    fun takenAway(chat: String) {
        val alone = last[chat]?.singleOrNull()?.takeUnless { isGone(it.text) } ?: return
        writableDatabase.put(Deleted(alone, null, isSure = false))
        look()
    }

    private fun SQLiteDatabase.put(deleted: Deleted) {
        val values = deleted.message.values()
        values.put("now", deleted.now)
        values.put("found", now())
        values.put("sure", deleted.isSure)
        val sureWins = if (deleted.isSure) SQLiteDatabase.CONFLICT_REPLACE else KEEP_FIRST
        insertWithOnConflict(DELETED, null, values, sureWins)
    }

    /** Reading all messages each time would cost battery, so only when a screen shows them. */
    private fun isWatched() = _kept.value == null || _kept.subscriptionCount.value > 0

    /** Takes the old ones away, and shows the others. */
    @Synchronized
    fun look() {
        writableDatabase.deleteOld()
        val deleted =
            newestFirst(DELETED) {
                val isSure = it.getInt(it.getColumnIndexOrThrow("sure")) == 1
                Deleted(message(it), it.getString(it.getColumnIndexOrThrow("now")), isSure)
            }
        _kept.value = Kept(deleted, newestFirst(SEEN, ::message).filterNot { isGone(it.text) })
    }

    private fun <T> newestFirst(
        table: String,
        read: (Cursor) -> T,
    ): List<T> = readableDatabase.query(table, null, null, null, null, null, "at DESC").use { it.all(read) }

    private fun SQLiteDatabase.deleteOld() {
        delete(SEEN, "at < ?", before(SEEN_DAYS))
        delete(DELETED, "found < ?", before(KEEP_DAYS))
    }

    @Synchronized
    fun clear() {
        writableDatabase.delete(SEEN, null, null)
        writableDatabase.delete(DELETED, null, null)
        last.clear()
        look()
    }

    private fun before(days: Long) = arrayOf("${now() - TimeUnit.DAYS.toMillis(days)}")

    companion object {
        const val KEEP_DAYS = 30L

        /** WhatsApp lets people delete for about two days. */
        const val SEEN_DAYS = 3L
        private const val KEEP_FIRST = SQLiteDatabase.CONFLICT_IGNORE

        @Volatile
        private var only: MessageStore? = null // why: the screen and Android's listener share one

        fun of(context: Context): MessageStore =
            only ?: synchronized(this) { only ?: MessageStore(context.applicationContext).also { only = it } }
    }
}

private fun Message.values() =
    ContentValues().apply {
        put("chat", chat)
        put("name", chatName)
        put("sender", sender)
        put("at", at)
        put("text", text)
    }

private fun message(row: Cursor): Message {
    fun text(name: String) = row.getString(row.getColumnIndexOrThrow(name))
    return Message(
        text("chat"),
        text("name"),
        text("sender"),
        row.getLong(row.getColumnIndexOrThrow("at")),
        text("text"),
    )
}

private fun <T> Cursor.all(read: (Cursor) -> T): List<T> =
    generateSequence {
        takeIf { moveToNext() }
    }.map(read).toList()
