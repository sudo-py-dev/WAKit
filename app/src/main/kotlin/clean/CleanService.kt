package com.wakit.app.clean

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.wakit.app.MainActivity
import com.wakit.app.R
import com.wakit.app.WakitApp
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch

/** Tells Android and the person how far the look for junk is, so it goes on when the app is not on the screen. */
class CleanService : Service() {
    private val scope = MainScope()
    private val app get() = application as WakitApp

    /** Without it the phone sleeps soon after the screen is off, and the look waits. */
    private val awake by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WAKit:clean")
            .apply { setReferenceCounted(false) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val search = app.junkSearch
        showAsWorking(working(search.state.value))
        awake.acquire(LONGEST_MS)
        if (intent?.action == STOP) search.stop()
        scope.launch {
            search.state.takeWhile { it.isRunning }.collect { manager().notify(WORKING, working(it)) }
            finish(startId)
        }
        return START_NOT_STICKY
    }

    /** Android lets this kind of work go on for some hours only. */
    override fun onTimeout(
        startId: Int,
        fgsType: Int,
    ) = stopSelf()

    override fun onDestroy() {
        scope.cancel()
        awake.release()
    }

    private fun finish(startId: Int) {
        val state = app.junkSearch.state.value
        if (!app.isVisible && state.junk.isNotEmpty()) {
            val looked = state.junk.size
            result(resources.getQuantityString(R.plurals.junk_looked, looked, looked))
        }
        stopSelf(startId) // a newer start goes on
    }

    private fun result(text: String) =
        manager().notify(
            RESULT,
            builder(R.drawable.ic_cleaning_services).setContentText(text).setAutoCancel(true).build(),
        )

    private fun working(state: Searching): Notification {
        val steps = state.steps
        return builder(R.drawable.ic_cleaning_services)
            .setContentText(
                if (steps == null) {
                    getString(R.string.looking_for_junk)
                } else {
                    getString(R.string.junk_progress, steps.done, steps.total)
                },
            ).setProgress(if (steps == null) 0 else steps.total, if (steps == null) 0 else steps.done, steps == null)
            .setOngoing(true)
            .addAction(R.drawable.ic_close, getString(R.string.cancel), stopIntent())
            .build()
    }

    private fun builder(icon: Int): NotificationCompat.Builder {
        manager().createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.looking_for_junk), NotificationManager.IMPORTANCE_LOW),
        )
        return NotificationCompat
            .Builder(this, CHANNEL)
            .setSmallIcon(icon)
            .setContentTitle(getString(R.string.looking_for_junk))
            .setContentIntent(openClean())
    }

    private fun openClean() =
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .setAction(MainActivity.SHOW_CLEAN)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
                ),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun stopIntent() =
        PendingIntent.getService(
            this,
            0,
            Intent(this, CleanService::class.java).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

    private fun manager() = getSystemService(NotificationManager::class.java)

    /** Not with ServiceCompat: it drops the kind "media processing", and Android 15 closes an app without a kind. */
    private fun showAsWorking(notification: Notification) =
        when {
            Build.VERSION.SDK_INT >= 35 ->
                startForeground(WORKING, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING)
            Build.VERSION.SDK_INT >= 29 ->
                startForeground(WORKING, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            else -> startForeground(WORKING, notification)
        }

    companion object {
        private const val CHANNEL = "clean"
        private const val STOP = "stop"
        private const val WORKING = 1
        private const val RESULT = 2

        /** Android stops this kind of work after 6 hours too. */
        private const val LONGEST_MS = 6 * 60 * 60 * 1_000L

        fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, CleanService::class.java))
            } catch (_: IllegalStateException) {
                // Android refuses it from the background. The look goes on in the app
            }
        }
    }
}
