package ch.rolfwalker.calwidget.render

import android.graphics.Color
import ch.rolfwalker.calwidget.data.Agenda
import ch.rolfwalker.calwidget.data.Ev
import ch.rolfwalker.calwidget.data.Resolved
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Invented events for previews (widget picker, app gallery before the calendar permission is granted). */
object Sample {
    val MOCK_DAY: LocalDate = LocalDate.of(2026, 12, 6)
    const val MOCK_NOW = 13 * 60 + 10

    private class Cal(val id: Long, val name: String, val color: Int)

    private val priv = Cal(1, "Privat", Color.parseColor("#2F6BDC"))
    private val work = Cal(2, "Arbeit", Color.parseColor("#D1560A"))
    private val fam = Cal(3, "Familie", Color.parseColor("#1C8C55"))
    private val bday = Cal(4, "Geburtstage", Color.parseColor("#A53FC7"))
    private val hol = Cal(5, "Feiertage", Color.parseColor("#C7332B"))

    /** (day offset from today, title, calendar, start "HH:mm" or null = all day, end). */
    private data class Row(val off: Int, val title: String, val cal: Cal, val s: String? = null, val e: String? = null)

    private val rows = listOf(
        Row(0, "Samichlaus", hol),
        Row(0, "Brunch bei Mama", fam, "10:30", "12:30"),
        Row(0, "Wanderung Uetliberg", priv, "14:00", "16:30"),
        Row(0, "Wochenplanung", work, "20:00", "20:30"),
        Row(1, "Daily Stand-up", work, "08:30", "08:45"),
        Row(1, "Kundentermin Meier AG", work, "09:00", "10:30"),
        Row(1, "Mittag mit Sandra", priv, "12:15", "13:15"),
        Row(1, "Zahnarzt", priv, "14:30", "15:30"),
        Row(1, "Elternabend", fam, "19:30", "21:00"),
        Row(2, "Mariä Empfängnis", hol),
        Row(2, "Sprint Review", work, "10:00", "11:30"),
        Row(2, "Fitness", priv, "18:00", "19:00"),
        Row(3, "Geburtstag Tante Ursula", bday),
        Row(3, "Reise nach Bern", work, "07:45", "09:15"),
        Row(4, "Teamlunch", work, "12:00", "13:30"),
        Row(5, "Firmen-Weihnachtsessen", work, "18:30", "22:00"),
        Row(6, "Weihnachtsmarkt Basel", fam, "15:00", "19:00"),
        Row(-5, "Retro", work, "14:00", "15:00"),
        Row(-3, "Yoga", priv, "18:30", "19:30"),
        Row(-2, "Pizza-Abend", fam, "19:00", "21:00"),
        Row(-1, "Markt", priv, "09:00", "11:00"),
        Row(8, "Fitness", priv, "18:00", "19:00"),
        Row(9, "Review", work, "10:00", "11:00"),
        Row(10, "Offerte", work, "09:00", "12:00"),
        Row(11, "Yoga", priv, "18:30", "19:30"),
        Row(12, "Firmen-Apéro", work, "17:00", "19:00"),
        Row(13, "Geschenke", priv, "10:00", "12:00"),
        Row(14, "4. Advent", hol),
        Row(14, "Backen", fam, "14:00", "17:00"),
        Row(15, "Winteranfang", hol),
        Row(17, "Christbaum", fam, "16:00", "18:00"),
        Row(18, "Heiligabend", hol),
        Row(18, "Familie", fam, "17:00", "22:00"),
        Row(19, "Weihnachten", hol),
        Row(20, "Stephanstag", hol),
        Row(25, "Silvester", hol),
        Row(25, "Party", priv, "20:00", "23:59"),
        Row(26, "Neujahr", hol),
        Row(27, "Berchtoldstag", hol),
    )

    fun agenda(today: LocalDate): Agenda {
        val zone = ZoneId.systemDefault()
        var id = 1L
        val events = rows.map { r ->
            val day = today.plusDays(r.off.toLong())
            val allDay = r.s == null
            val begin: Long
            val end: Long
            if (allDay) {
                begin = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                end = day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            } else {
                fun at(t: String): Long {
                    val (h, m) = t.split(":").map { it.toInt() }
                    return day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()
                }
                begin = at(r.s!!)
                end = at(r.e!!)
            }
            Ev(id++, r.cal.id, r.title, begin, end, allDay, r.cal.color, r.cal.name, null)
        }
        return Agenda.of(events, zone)
    }

    /** One invented event for the debug build, which writes them into a device calendar. */
    class Seed(val offset: Int, val title: String, val calendar: String, val color: Int, val start: String?, val end: String?)

    fun seeds() = rows.map { Seed(it.off, it.title, it.cal.name, it.cal.color, it.s, it.e) }

    /** The state of the mockups: Sunday 06.12.2026, 13:10. */
    fun snap(cfg: Resolved, today: LocalDate = MOCK_DAY, nowMin: Int = MOCK_NOW) = Snap(today, nowMin, agenda(today), cfg)
}
