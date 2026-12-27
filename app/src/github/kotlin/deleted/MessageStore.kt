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

/** The messages, only on this phone. The file is in the folder that Android never puts in a backup. */
class MessageStore(
    context: Context,
    private val now: () -> Long = System::currentTimeMillis,
) : SQLiteOpenHelper(context, context.noBackupFilesDir.resolve("messages.db").path, null, 1) {
    private val _deleted = MutableStateFlow<List<Deleted>?>(null)

    /** The newest first. Null until [look] was here. */
    val deleted = _deleted.asStateFlow()

    /** What each chat's notification showed the last time. */
    private val last = mutableMapOf<String, List<Message>>()

    override fun onCreate(db: SQLiteDatabase) {
        val message = "chat TEXT, name TEXT, sender TEXT, at INTEGER, text TEXT"
        db.execSQL("CREATE TABLE $SEEN ($message, UNIQUE(chat, sender, at, text))")
        db.execSQL("CREATE TABLE $DELETED ($message, now TEXT, found INTEGER, UNIQUE(chat, sender, at, text))")
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        old: Int,
        new: Int,
    ) = Unit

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
            messages.filter { it !in seen }.forEach { insertWithOnConflict(SEEN, null, it.values(), KEEP_FIRST) }
            found.forEach {
                val values = it.message.values()
                values.put("now", it.now)
                values.put("found", now())
                insertWithOnConflict(DELETED, null, values, KEEP_FIRST)
            }
        }
        if (found.isNotEmpty() || _deleted.value == null) look()
    }

    /** Takes the old ones away, and shows the others. */
    @Synchronized
    fun look() {
        writableDatabase.delete(SEEN, "at < ?", before(SEEN_DAYS))
        writableDatabase.delete(DELETED, "found < ?", before(KEEP_DAYS))
        _deleted.value =
            readableDatabase.query(DELETED, null, null, null, null, null, "at DESC").use { rows ->
                rows.all { Deleted(message(it), it.getString(it.getColumnIndexOrThrow("now"))) }
            }
    }

    /** Also what is kept only to compare. */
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
