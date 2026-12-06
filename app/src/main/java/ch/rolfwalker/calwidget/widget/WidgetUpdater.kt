package ch.rolfwalker.calwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.provider.CalendarContract
import android.widget.RemoteViews
import ch.rolfwalker.calwidget.R
import ch.rolfwalker.calwidget.data.CalendarRepo
import ch.rolfwalker.calwidget.data.Settings
import ch.rolfwalker.calwidget.render.Fmt
import ch.rolfwalker.calwidget.render.Nav
import ch.rolfwalker.calwidget.render.Renderer
import ch.rolfwalker.calwidget.render.Snap
import ch.rolfwalker.calwidget.render.Variant
import ch.rolfwalker.calwidget.render.Variants
import ch.rolfwalker.calwidget.ui.MainActivity
import java.time.LocalDate

/** Draws the widget bitmaps and hands them to the launcher. */
object WidgetUpdater {
    const val ACTION_NAV = "ch.rolfwalker.calwidget.NAV"
    const val EXTRA_ID = "id"
    const val EXTRA_DELTA = "delta"

    /** The layout a widget was added with, from its provider. */
    private fun defaultVariant(mgr: AppWidgetManager, id: Int): Variant? {
        val cls = mgr.getAppWidgetInfo(id)?.provider?.className ?: return null
        return Providers.variantOf(cls)?.let { Variants.byId(it) }
    }

    fun variantFor(ctx: Context, id: Int, base: Variant): Variant {
        val chosen = Settings.widget(ctx, id).variant?.let { v -> Variants.all.firstOrNull { it.id == v } }
        return chosen?.takeIf { it.size == base.size } ?: base
    }

    private fun sizeDp(ctx: Context, mgr: AppWidgetManager, id: Int, v: Variant): Pair<Float, Float> {
        val o = mgr.getAppWidgetOptions(id)
        val land = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val w = o.getInt(if (land) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val h = o.getInt(if (land) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        return (if (w > 40) w.toFloat() else v.size.refW) to (if (h > 40) h.toFloat() else v.size.refH)
    }

    fun update(ctx: Context, id: Int) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val base = defaultVariant(mgr, id) ?: return
        mgr.updateAppWidget(id, build(ctx, mgr, id, variantFor(ctx, id, base)))
    }

    fun updateAll(ctx: Context) {
        Settings.init(ctx)
        val mgr = AppWidgetManager.getInstance(ctx)
        for ((cls, _) in Providers.all) {
            for (id in mgr.getAppWidgetIds(ComponentName(ctx, cls))) runCatching { update(ctx, id) }
        }
    }

    fun hasWidgets(ctx: Context): Boolean {
        val mgr = AppWidgetManager.getInstance(ctx)
        return Providers.all.any { (cls, _) -> mgr.getAppWidgetIds(ComponentName(ctx, cls)).isNotEmpty() }
    }

    private fun build(ctx: Context, mgr: AppWidgetManager, id: Int, v: Variant): RemoteViews {
        val cfg = Settings.resolve(Settings.global.value, Settings.widget(ctx, id), LocalDate.now())
        val (w, h) = sizeDp(ctx, mgr, id, v)
        val snap = Snap.live(ctx, v, cfg)
        val bmp = Renderer.render(ctx, v, w, h, snap, Renderer.pal(ctx, cfg))
        val layout = when (v.nav) {
            Nav.Month, Nav.Days3 -> R.layout.widget_nav3
            Nav.Menu -> R.layout.widget_nav2
            Nav.MiniMonth -> R.layout.widget_mini
            Nav.None -> R.layout.widget_plain
        }
        val rv = RemoteViews(ctx.packageName, layout)
        rv.setImageViewBitmap(R.id.img, bmp)
        rv.setContentDescription(R.id.img, describe(snap))
        val open = if (snap.access) openCalendar(ctx, id) else openApp(ctx, id)
        rv.setOnClickPendingIntent(R.id.root, open)
        rv.setOnClickPendingIntent(R.id.img, open)
        when (v.nav) {
            Nav.Month, Nav.Days3 -> {
                rv.setOnClickPendingIntent(R.id.btn_a, navIntent(ctx, id, -1))
                rv.setOnClickPendingIntent(R.id.btn_b, navIntent(ctx, id, 1))
                rv.setOnClickPendingIntent(R.id.btn_c, newEvent(ctx, id))
            }
            Nav.Menu -> {
                rv.setOnClickPendingIntent(R.id.btn_b, configure(ctx, id))
                rv.setOnClickPendingIntent(R.id.btn_c, newEvent(ctx, id))
            }
            Nav.MiniMonth -> {
                rv.setOnClickPendingIntent(R.id.btn_a, navIntent(ctx, id, -1))
                rv.setOnClickPendingIntent(R.id.btn_b, navIntent(ctx, id, 1))
            }
            Nav.None -> {}
        }
        return rv
    }

    /** Spoken summary for screen readers. */
    private fun describe(s: Snap): String {
        if (!s.access) return "Kalenderzugriff erlauben"
        val list = s.on(s.today).take(4)
        val head = "${Fmt.WD_LONG[Fmt.dow(s.today)]}, ${Fmt.date(s.today)}"
        if (list.isEmpty()) return "$head. Keine Termine."
        return head + ". " + list.joinToString(". ") { (if (it.allDay) "" else Fmt.time(it.startMin) + " ") + it.title }
    }

    private const val IMMUTABLE = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    private fun openCalendar(ctx: Context, id: Int): PendingIntent {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/${System.currentTimeMillis()}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val intent = if (view.resolveActivity(ctx.packageManager) != null) view else Intent(ctx, MainActivity::class.java)
        return PendingIntent.getActivity(ctx, id * 10, intent, IMMUTABLE)
    }

    private fun openApp(ctx: Context, id: Int) =
        PendingIntent.getActivity(ctx, id * 10, Intent(ctx, MainActivity::class.java), IMMUTABLE)

    private fun newEvent(ctx: Context, id: Int): PendingIntent {
        val insert = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val intent = if (insert.resolveActivity(ctx.packageManager) != null) insert else Intent(ctx, MainActivity::class.java)
        return PendingIntent.getActivity(ctx, id * 10 + 3, intent, IMMUTABLE)
    }

    private fun configure(ctx: Context, id: Int): PendingIntent {
        val intent = Intent(ctx, ConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .setData(Uri.parse("calwidget://config/$id"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(ctx, id * 10 + 4, intent, IMMUTABLE)
    }

    private fun navIntent(ctx: Context, id: Int, delta: Int): PendingIntent {
        val intent = Intent(ctx, NavReceiver::class.java).setAction(ACTION_NAV)
            .putExtra(EXTRA_ID, id).putExtra(EXTRA_DELTA, delta)
            .setData(Uri.parse("calwidget://nav/$id/$delta"))
        return PendingIntent.getBroadcast(ctx, id * 10 + (if (delta < 0) 1 else 2), intent, IMMUTABLE)
    }
}

/** Month / day buttons of the widgets. */
class NavReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WidgetUpdater.ACTION_NAV) return
        val id = intent.getIntExtra(WidgetUpdater.EXTRA_ID, -1)
        val delta = intent.getIntExtra(WidgetUpdater.EXTRA_DELTA, 0)
        if (id < 0) return
        Settings.init(context)
        val w = Settings.widget(context, id)
        Settings.setWidget(context, id, w.copy(offset = (w.offset + delta).coerceIn(-36, 36)))
        val pending = goAsync()
        Thread {
            try { WidgetUpdater.update(context, id) } finally { pending.finish() }
        }.start()
    }
}
