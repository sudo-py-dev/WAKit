package com.wakit.app.secure

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Knows if a private part of the app is open or locked. It starts locked, so it is also locked after Android
 * closed the app. A short way out, to the camera or a file picker, does not lock: [rest] is how long.
 */
class AppLock(
    private val rest: Long = 30_000,
    private val now: () -> Long = SystemClock::elapsedRealtime, // not the clock on the wall, which people can turn back
) {
    /** The screen sees it at once. With a flow, one picture with the messages could be drawn after the time is over. */
    var isOpen by mutableStateOf(false) // why: it opens and closes
        private set
    private var leftAt: Long? = null // why: the moment changes each time

    fun opened() {
        leftAt = null
        isOpen = true
    }

    /** From onStop. Turning the phone comes here too, and is back at once. */
    fun left() {
        leftAt = now()
    }

    /** Before anything is drawn. */
    fun back() {
        val since = leftAt ?: return
        if (now() - since >= rest) isOpen = false
        leftAt = null
    }
}
