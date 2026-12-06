package ch.rolfwalker.calwidget.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import java.time.LocalDate
import java.time.ZoneId

/** Reads calendars and events from the system calendar provider. */
object CalendarRepo {
    fun hasAccess(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun calendars(ctx: Context): List<CalInfo> {
        if (!hasAccess(ctx)) return emptyList()
        val out = ArrayList<CalInfo>()
        try {
            ctx.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(
                    CalendarContract.Calendars._ID,
                    CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                    CalendarContract.Calendars.ACCOUNT_NAME,
                    CalendarContract.Calendars.CALENDAR_COLOR,
                    CalendarContract.Calendars.VISIBLE,
                ),
                null, null,
                "${CalendarContract.Calendars.ACCOUNT_NAME} COLLATE NOCASE, ${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} COLLATE NOCASE",
            )?.use { c ->
                while (c.moveToNext()) {
                    out += CalInfo(c.getLong(0), c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getInt(3), c.getInt(4) != 0)
                }
            }
        } catch (_: SecurityException) {
        }
        return out
    }

    /** Events from [from] (inclusive) to [to] (inclusive). [calIds] null means every calendar. */
    fun load(ctx: Context, from: LocalDate, to: LocalDate, calIds: Set<Long>?, hideDeclined: Boolean): Agenda {
        if (!hasAccess(ctx)) return Agenda.EMPTY
        if (calIds != null && calIds.isEmpty()) return Agenda.EMPTY
        val zone = ZoneId.systemDefault()
        // One day of slack on both sides: all-day events are stored as UTC midnights.
        val begin = from.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = to.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, begin)
            ContentUris.appendId(it, end)
        }.build()
        val where = buildList {
            if (calIds != null) add("${CalendarContract.Instances.CALENDAR_ID} IN (${calIds.joinToString(",")})")
            if (hideDeclined) add("${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != ${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED}")
        }.joinToString(" AND ").ifEmpty { null }
        val events = ArrayList<Ev>()
        try {
            ctx.contentResolver.query(
                uri,
                arrayOf(
                    CalendarContract.Instances.EVENT_ID,
                    CalendarContract.Instances.CALENDAR_ID,
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY,
                    CalendarContract.Instances.EVENT_COLOR,
                    CalendarContract.Instances.CALENDAR_COLOR,
                    CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
                    CalendarContract.Instances.EVENT_LOCATION,
                ),
                where, null, "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val eventColor = c.getInt(6)
                    events += Ev(
                        id = c.getLong(0),
                        calId = c.getLong(1),
                        title = c.getString(2).orEmpty().ifBlank { "(Ohne Titel)" },
                        begin = c.getLong(3),
                        end = c.getLong(4),
                        allDay = c.getInt(5) != 0,
                        color = if (eventColor != 0) eventColor else c.getInt(7),
                        calName = c.getString(8).orEmpty(),
                        location = c.getString(9)?.ifBlank { null },
                    )
                }
            }
        } catch (_: SecurityException) {
        }
        return Agenda.of(events, zone)
    }
}
