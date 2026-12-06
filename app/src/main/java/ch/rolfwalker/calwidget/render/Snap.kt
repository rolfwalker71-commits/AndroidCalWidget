package ch.rolfwalker.calwidget.render

import android.content.Context
import ch.rolfwalker.calwidget.data.Agenda
import ch.rolfwalker.calwidget.data.CalendarRepo
import ch.rolfwalker.calwidget.data.Occ
import ch.rolfwalker.calwidget.data.Resolved
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/** Everything a widget needs to draw itself: the moment, the events and the settings. */
class Snap(
    val today: LocalDate,
    val nowMin: Int,
    val agenda: Agenda,
    val cfg: Resolved,
    val access: Boolean = true,
) {
    val mondayFirst get() = cfg.weekStartMonday

    /** Month shown by the month widgets with navigation. */
    val month: YearMonth get() = YearMonth.from(today).plusMonths(cfg.offset.toLong())

    /** Day whose events the big month widget lists. */
    val selected: LocalDate get() = if (cfg.offset == 0) today else month.atDay(1)

    fun on(d: LocalDate): List<Occ> = agenda.on(d)

    fun isPast(o: Occ) = !o.allDay && (o.date.isBefore(today) || (o.date == today && o.endMin < nowMin))

    /** Today's events that are not over yet (all-day events always count). */
    fun upcoming(): List<Occ> = on(today).filter { it.allDay || it.endMin >= nowMin }

    /** Next timed events from now on, looking up to 45 days ahead. */
    fun nextTimed(count: Int): List<Occ> {
        val out = ArrayList<Occ>()
        for (i in 0..45) {
            val d = today.plusDays(i.toLong())
            for (o in on(d)) {
                if (o.allDay) continue
                if (i == 0 && o.endMin <= nowMin) continue
                out += o
                if (out.size == count) return out
            }
        }
        return out
    }

    fun dayLabel(d: LocalDate): String = when (d) {
        today -> "Heute"
        today.plusDays(1) -> "Morgen"
        else -> Fmt.WD_LONG[Fmt.dow(d)]
    }

    companion object {
        /** The dates a variant needs to have loaded. */
        fun range(v: Variant, today: LocalDate, cfg: Resolved): Pair<LocalDate, LocalDate> {
            var from = today.minusDays(7)
            var to = today.plusDays(45)
            fun cover(ym: YearMonth) {
                val w = Fmt.weeks(ym, cfg.weekStartMonday)
                if (w.first().first().isBefore(from)) from = w.first().first()
                if (w.last().last().isAfter(to)) to = w.last().last()
            }
            when (v.id) {
                "22c" -> cover(YearMonth.from(today))
                "42d", "44a", "44d" -> cover(YearMonth.from(today).plusMonths(cfg.offset.toLong()))
                "44c" -> {
                    val a = today.plusDays(3L * cfg.offset)
                    if (a.isBefore(from)) from = a
                    if (a.plusDays(3).isAfter(to)) to = a.plusDays(3)
                }
            }
            return from to to
        }

        fun live(ctx: Context, v: Variant, cfg: Resolved): Snap {
            val now = LocalDateTime.now()
            val today = now.toLocalDate()
            val access = CalendarRepo.hasAccess(ctx)
            val (from, to) = range(v, today, cfg)
            val agenda = CalendarRepo.load(ctx, from, to, cfg.calIds, cfg.hideDeclined)
            return Snap(today, now.hour * 60 + now.minute, agenda, cfg, access)
        }
    }
}
