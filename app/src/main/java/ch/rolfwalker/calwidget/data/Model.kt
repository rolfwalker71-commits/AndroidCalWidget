package ch.rolfwalker.calwidget.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** A calendar of the device (Google, Exchange, local …). */
data class CalInfo(val id: Long, val name: String, val account: String, val color: Int, val visible: Boolean)

/** One event instance as returned by the calendar provider (recurring events already expanded). */
data class Ev(
    val id: Long,
    val calId: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val color: Int,
    val calName: String,
    val location: String?,
)

/** The part of an event that falls on one day; times are minutes since midnight (0..1440). */
data class Occ(val ev: Ev, val date: LocalDate, val allDay: Boolean, val startMin: Int, val endMin: Int) {
    val title get() = ev.title
}

/** Events indexed by local day. */
class Agenda(val byDay: Map<LocalDate, List<Occ>>) {
    fun on(date: LocalDate): List<Occ> = byDay[date].orEmpty()

    companion object {
        val EMPTY = Agenda(emptyMap())

        fun of(events: List<Ev>, zone: ZoneId = ZoneId.systemDefault()): Agenda {
            val map = HashMap<LocalDate, MutableList<Occ>>()
            for (e in events) {
                if (e.allDay) {
                    // All-day events are stored as UTC midnights, independent of the time zone.
                    val s = Instant.ofEpochMilli(e.begin).atZone(ZoneOffset.UTC).toLocalDate()
                    var endEx = Instant.ofEpochMilli(e.end).atZone(ZoneOffset.UTC).toLocalDate()
                    if (!endEx.isAfter(s)) endEx = s.plusDays(1)
                    var d = s
                    while (d.isBefore(endEx) && d.isBefore(s.plusDays(400))) {
                        map.getOrPut(d) { mutableListOf() }.add(Occ(e, d, true, 0, 1440))
                        d = d.plusDays(1)
                    }
                } else {
                    val sdt = Instant.ofEpochMilli(e.begin).atZone(zone)
                    val edt = Instant.ofEpochMilli(maxOf(e.end, e.begin)).atZone(zone)
                    val first = sdt.toLocalDate()
                    val last = Instant.ofEpochMilli(maxOf(e.end, e.begin + 1) - 1).atZone(zone).toLocalDate()
                    var d = first
                    while (!d.isAfter(last) && d.isBefore(first.plusDays(60))) {
                        val sm = if (d == first) sdt.hour * 60 + sdt.minute else 0
                        val em = if (d == last) (if (edt.toLocalDate() == d) edt.hour * 60 + edt.minute else 1440) else 1440
                        map.getOrPut(d) { mutableListOf() }.add(Occ(e, d, false, sm, maxOf(em, sm)))
                        d = d.plusDays(1)
                    }
                }
            }
            val sorted = map.mapValues { (_, l) ->
                l.sortedWith(compareBy<Occ>({ !it.allDay }, { it.startMin }, { it.endMin }, { it.title.lowercase() }))
            }
            return Agenda(sorted)
        }
    }
}
