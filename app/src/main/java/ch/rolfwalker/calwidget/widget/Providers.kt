package ch.rolfwalker.calwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ch.rolfwalker.calwidget.data.Settings
import java.util.concurrent.TimeUnit

/** Base of the 14 widget receivers: each one is a layout in the launcher's widget list. */
abstract class CalWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Settings.init(context)
        val pending = goAsync()
        Thread {
            try { appWidgetIds.forEach { runCatching { WidgetUpdater.update(context, it) } } } finally { pending.finish() }
        }.start()
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle) {
        Settings.init(context)
        val pending = goAsync()
        Thread {
            try { runCatching { WidgetUpdater.update(context, appWidgetId) } } finally { pending.finish() }
        }.start()
    }

    override fun onEnabled(context: Context) = Refresh.schedule(context)

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { Settings.deleteWidget(context, it) }
    }
}

class W22a : CalWidgetProvider()
class W22b : CalWidgetProvider()
class W22c : CalWidgetProvider()
class W22d : CalWidgetProvider()
class W22e : CalWidgetProvider()
class W22f : CalWidgetProvider()
class W42a : CalWidgetProvider()
class W42b : CalWidgetProvider()
class W42c : CalWidgetProvider()
class W42d : CalWidgetProvider()
class W44a : CalWidgetProvider()
class W44b : CalWidgetProvider()
class W44c : CalWidgetProvider()
class W44d : CalWidgetProvider()

object Providers {
    val all: List<Pair<Class<out CalWidgetProvider>, String>> = listOf(
        W22a::class.java to "22a", W22b::class.java to "22b", W22c::class.java to "22c",
        W22d::class.java to "22d", W22e::class.java to "22e", W22f::class.java to "22f",
        W42a::class.java to "42a", W42b::class.java to "42b", W42c::class.java to "42c", W42d::class.java to "42d",
        W44a::class.java to "44a", W44b::class.java to "44b", W44c::class.java to "44c", W44d::class.java to "44d",
    )

    fun variantOf(className: String): String? = all.firstOrNull { it.first.name == className }?.second
}

/** Keeps the widgets fresh: every 15 minutes and whenever the date, time zone or the calendar changes. */
object Refresh {
    fun schedule(ctx: Context) {
        val request = PeriodicWorkRequestBuilder<RefreshWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("refresh", ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

class RefreshWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        WidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}

/** Date change, time change, calendar change, boot, app update. */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Settings.init(context)
        val pending = goAsync()
        Thread {
            try {
                if (WidgetUpdater.hasWidgets(context)) Refresh.schedule(context)
                WidgetUpdater.updateAll(context)
            } finally { pending.finish() }
        }.start()
    }
}
