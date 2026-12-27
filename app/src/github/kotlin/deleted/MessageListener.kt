package com.wakit.app.deleted

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.wakit.app.share.WhatsApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Android calls it for each notification, but only after the person turned it on. Others than WhatsApp are not read. */
class MessageListener : NotificationListenerService() {
    /** One after the other, so nothing is compared with the wrong text. */
    private val work = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    /** What came while the app was not there. */
    override fun onListenerConnected() {
        MessageAccess.isConnected = true
        try {
            activeNotifications.orEmpty().forEach(::read)
        } catch (_: RuntimeException) {
            // Android took the access back in this moment
            return
        }
    }

    override fun onListenerDisconnected() {
        MessageAccess.isConnected = false
    }

    override fun onNotificationPosted(event: StatusBarNotification) = read(event)

    /** WhatsApp takes the notification away when its only message is deleted, and also when the chat is read. */
    override fun onNotificationRemoved(
        event: StatusBarNotification,
        ranking: RankingMap?,
        reason: Int,
    ) {
        if (reason != REASON_APP_CANCEL && reason != REASON_APP_CANCEL_ALL) return
        if (event.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        // Android gives it here without its messages
        keep(event) { takenAway(chatOf(event.packageName, event.tag, event.notification)) }
    }

    private fun read(event: StatusBarNotification) =
        keep(event) { add(messagesIn(event.packageName, event.tag, event.notification)) }

    private fun keep(
        event: StatusBarNotification,
        what: MessageStore.() -> Unit,
    ) {
        if (WhatsApp.entries.none { it.appId == event.packageName }) return
        work.launch {
            try {
                MessageStore.of(this@MessageListener).what()
            } catch (_: RuntimeException) {
                // why: one strange notification, or a full phone, may not stop the others
                return@launch
            }
        }
    }

    override fun onDestroy() {
        work.cancel()
        super.onDestroy()
    }
}

/** Android's switch for reading notifications. The app cannot turn it on by itself. */
object MessageAccess {
    private fun listener(context: Context) = ComponentName(context, MessageListener::class.java)

    fun isOn(context: Context): Boolean =
        context
            .getSystemService(NotificationManager::class.java)
            ?.isNotificationListenerAccessGranted(listener(context)) == true

    @Volatile
    var isConnected = false // why: only Android's service hears it, and the screen needs it

    /** Some phones forget to start it again. Android connects only what was let go before, so it is let go first. */
    fun connect(context: Context) {
        if (isConnected || Build.VERSION.SDK_INT < 34) return
        NotificationListenerService.requestUnbind(listener(context))
        NotificationListenerService.requestRebind(listener(context))
    }

    /** Right at WAKit's own switch, or on Android 10 and older at the list. */
    fun ownSwitch(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= 30) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener(context).flattenToString())
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }
}
