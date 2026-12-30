package com.wakit.app.quick

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.wakit.app.MainActivity
import com.wakit.app.WakitApp
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val WORK = "status widget"

/** Android calls it when a widget is added or taken away. */
class StatusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = StatusWidget()

    /**
     * WhatsApp does not tell when a status comes or ends, so it looks once an hour. It never wakes the phone for it,
     * and without a widget nothing runs.
     */
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val look = PeriodicWorkRequestBuilder<LookForStatuses>(1, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, look)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }
}

class LookForStatuses(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        refreshStatusWidget(applicationContext)
        return Result.success()
    }
}

/** Without a widget nothing is read. */
suspend fun refreshStatusWidget(context: Context) {
    if (GlanceAppWidgetManager(context).getGlanceIds(StatusWidget::class.java).isEmpty()) return
    (context.applicationContext as WakitApp).statusNews.look()
    StatusWidget().updateAll(context)
}

/** Android itself asks the person. Null when the launcher cannot do it. */
fun offerStatusWidget(activity: MainActivity): (() -> Unit)? {
    if (!AppWidgetManager.getInstance(activity).isRequestPinAppWidgetSupported) return null
    return {
        activity.lifecycleScope.launch {
            GlanceAppWidgetManager(activity).requestPinGlanceAppWidget(StatusWidgetReceiver::class.java)
        }
    }
}
