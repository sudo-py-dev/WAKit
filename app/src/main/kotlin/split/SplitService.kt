package com.wakit.app.split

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
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import com.wakit.app.MainActivity
import com.wakit.app.R
import com.wakit.app.WakitApp
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch

/** Tells Android and the person that a video is being prepared, so it goes on when the app is not on the screen. */
class SplitService : Service() {
    private val scope = MainScope()
    private val app get() = application as WakitApp

    /** Without it the phone sleeps soon after the screen is off, and the video waits. */
    private val awake by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WAKit:split")
            .apply { setReferenceCounted(false) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        showAsWorking(working(app.splitter.state.value))
        awake.acquire(LONGEST_MS)
        if (intent?.action == CANCEL) app.splitter.cancel()
        scope.launch {
            app.splitter.state
                .takeWhile { it.isBusy }
                .map { it to (it.progress * 100).toInt() }
                .distinctUntilChanged { old, new -> old.second == new.second }
                .collect { (state, _) -> manager().notify(WORKING, working(state)) }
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
        val state = app.splitter.state.value
        if (!app.isVisible) {
            when {
                state.work is Work.Stopped -> result(R.string.split_stopped)
                state.job?.saved == true -> result(R.string.parts_saved)
                state.isReady -> result(R.string.parts_ready)
            }
        }
        stopSelf(startId) // a newer start goes on
    }

    private fun result(
        @StringRes text: Int,
    ) = manager().notify(RESULT, builder(R.drawable.ic_content_cut, text).setAutoCancel(true).build())

    private fun working(state: SplitState): Notification {
        val total = state.job?.parts?.size ?: 0
        val part = (state.work as? Work.Making)?.part ?: total
        return builder(R.drawable.ic_content_cut, R.string.preparing)
            .setContentText(getString(R.string.part_of, part, total))
            .setProgress(100, (state.progress * 100).toInt(), false)
            .setOngoing(true)
            .addAction(R.drawable.ic_close, getString(R.string.cancel), cancelIntent())
            .build()
    }

    private fun builder(
        icon: Int,
        @StringRes title: Int,
    ): NotificationCompat.Builder {
        manager().createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.split_video), NotificationManager.IMPORTANCE_LOW),
        )
        return NotificationCompat
            .Builder(this, CHANNEL)
            .setSmallIcon(icon)
            .setContentTitle(getString(title))
            .setContentIntent(openSplit())
    }

    private fun openSplit() =
        PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .setAction(MainActivity.SHOW_SPLIT)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
                ),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun cancelIntent() =
        PendingIntent.getService(
            this,
            0,
            Intent(this, SplitService::class.java).setAction(CANCEL),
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
        private const val CHANNEL = "split"
        private const val CANCEL = "cancel"
        private const val WORKING = 1
        private const val RESULT = 2

        /** Android stops this kind of work after 6 hours too. */
        private const val LONGEST_MS = 6 * 60 * 60 * 1_000L

        fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, SplitService::class.java))
            } catch (_: IllegalStateException) {
                // Android refuses it from the background. The work goes on in the app
            }
        }

        fun clearResult(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(RESULT)
    }
}
