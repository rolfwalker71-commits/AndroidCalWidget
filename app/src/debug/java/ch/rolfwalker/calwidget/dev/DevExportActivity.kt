package ch.rolfwalker.calwidget.dev

import android.app.Activity
import android.content.ContentUris
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.provider.CalendarContract
import ch.rolfwalker.calwidget.R
import ch.rolfwalker.calwidget.data.DesignMode
import ch.rolfwalker.calwidget.data.PerWidget
import ch.rolfwalker.calwidget.data.Settings
import ch.rolfwalker.calwidget.render.Renderer
import ch.rolfwalker.calwidget.render.Sample
import ch.rolfwalker.calwidget.render.Variants
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Debug only. `--es mode seed`: writes the invented events into a local calendar of the device.
 * `--es mode export`: renders every widget layout (picker previews) and the app icon into the app's files folder.
 */
class DevExportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Settings.init(this)
        when (intent.getStringExtra("mode")) {
            "seed" -> seed()
            "unseed" -> unseed()
            "export" -> export()
        }
        finish()
    }

    private fun local(uri: android.net.Uri) = uri.buildUpon()
        .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, "demo")
        .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL).build()

    private fun unseed() {
        contentResolver.delete(local(CalendarContract.Calendars.CONTENT_URI), null, null)
    }

    private fun seed() {
        unseed()
        val today = LocalDate.now()
        val ids = HashMap<String, Long>()
        for (s in Sample.seeds()) {
            val cal = ids.getOrPut(s.calendar) {
                val v = ContentValues().apply {
                    put(CalendarContract.Calendars.ACCOUNT_NAME, "demo")
                    put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
                    put(CalendarContract.Calendars.NAME, s.calendar)
                    put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, s.calendar)
                    put(CalendarContract.Calendars.CALENDAR_COLOR, s.color)
                    put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
                    put(CalendarContract.Calendars.OWNER_ACCOUNT, "demo")
                    put(CalendarContract.Calendars.VISIBLE, 1)
                    put(CalendarContract.Calendars.SYNC_EVENTS, 1)
                }
                ContentUris.parseId(contentResolver.insert(local(CalendarContract.Calendars.CONTENT_URI), v)!!)
            }
            val day = today.plusDays(s.offset.toLong())
            val allDay = s.start == null
            val zone = ZoneId.systemDefault()
            fun at(t: String): Long { val (h, m) = t.split(":").map { it.toInt() }; return day.atTime(h, m).atZone(zone).toInstant().toEpochMilli() }
            val v = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, cal)
                put(CalendarContract.Events.TITLE, s.title)
                put(CalendarContract.Events.ALL_DAY, if (allDay) 1 else 0)
                if (allDay) {
                    put(CalendarContract.Events.DTSTART, day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
                    put(CalendarContract.Events.DTEND, day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
                    put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
                } else {
                    put(CalendarContract.Events.DTSTART, at(s.start!!))
                    put(CalendarContract.Events.DTEND, at(s.end!!))
                    put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
                }
            }
            contentResolver.insert(CalendarContract.Events.CONTENT_URI, v)
        }
    }

    private fun export() {
        val out = File(filesDir, "export").apply { deleteRecursively(); mkdirs() }
        for (mode in listOf(DesignMode.Light, DesignMode.Dark)) {
            val cfg = Settings.resolve(Settings.global.value.copy(mode = mode), PerWidget(), Sample.MOCK_DAY)
            for (v in Variants.all) {
                val bmp = Renderer.render(this, v, v.size.refW, v.size.refH, Sample.snap(cfg), Renderer.pal(this, cfg))
                File(out, "${if (mode == DesignMode.Light) "preview" else "dark"}_${v.id}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        // Full-bleed square with rounded corners: the layers of the adaptive icon without the launcher's mask.
        val icon = getDrawable(R.mipmap.ic_launcher) as android.graphics.drawable.AdaptiveIconDrawable
        val bmp = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.clipPath(android.graphics.Path().apply { addRoundRect(0f, 0f, 512f, 512f, 112f, 112f, android.graphics.Path.Direction.CW) })
        // The icon layers are 108 dp; the visible part is the centre 72 dp.
        val inset = (512 * 18 / 72f).toInt()
        for (layer in listOf(icon.background, icon.foreground)) {
            layer.setBounds(-inset, -inset, 512 + inset, 512 + inset)
            layer.draw(canvas)
        }
        File(out, "icon.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
