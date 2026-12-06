package ch.rolfwalker.calwidget.render

import android.graphics.Paint
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private fun k(d: Dc) = (minOf(d.w, d.h) / 160f).coerceIn(0.85f, 1.4f)

/** 2 × 2 A: weekday in red, big day number, next events (like the iOS default widget). */
internal fun draw22a(d: Dc, s: Snap) {
    val p = d.pal
    val k = k(d)
    d.card()
    d.text(Fmt.WD_LONG[Fmt.dow(s.today)].uppercase(), 16f, 14f, 12f, p.red, 600, lh = 12f, ls = 0.09f)
    val big = 64f * k
    d.text(s.today.dayOfMonth.toString(), 14f, 30f, big, p.fg, 700, lh = big, ls = -0.045f)
    val list = s.upcoming()
    val n = minOf(list.size, ((d.h - 12f - (30f + big + 4f) + 4f) / 20f).toInt().coerceIn(0, 3))
    if (n == 0) {
        d.text("Keine Termine mehr", 16f, d.h - 12f - 15f, 12f, p.mute, lh = 15f)
        return
    }
    var y = d.h - 12f - (n * 16f + (n - 1) * 4f)
    for (o in list.take(n)) {
        d.eventLine(16f, y, d.w - 32f, o, s)
        y += 20f
    }
}

/** 2 × 2 B: date only, on the accent colour. */
internal fun draw22b(d: Dc, s: Snap) {
    val p = d.pal
    val k = k(d)
    d.card(withAlpha(p.acc, p.alpha))
    val pill = "KW ${Fmt.kw(s.today)}"
    val pw = d.textW(pill, 11f, 500) + 16f
    val room = d.w - 16f - pw - 8f - 16f
    val month = Fmt.MONTHS[s.today.monthValue - 1].let { if (d.textW(it, 14f, 500) <= room) it else Fmt.MON_SHORT[s.today.monthValue - 1] }
    d.text(month, 16f, 16f, 14f, p.onAcc, 500, lh = 14f, maxW = room)
    d.rr(d.w - 16f - pw, 13.5f, d.w - 16f, 32.5f, 9.5f, withAlpha(p.onAcc, 46))
    d.text(pill, d.w - 16f - pw / 2f, 13.5f, 11f, p.onAcc, 500, lh = 19f, align = Paint.Align.CENTER)
    val subTop = d.h - 14f - 16f
    d.text(Fmt.WD_LONG[Fmt.dow(s.today)], 16f, subTop, 16f, p.onAcc, 500, lh = 16f)
    val big = 92f * k
    d.text(s.today.dayOfMonth.toString(), 12f, subTop - 8f - big * 0.82f, big, p.onAcc, 700, lh = big * 0.82f, ls = -0.06f)
}

/** 2 × 2 C: compact month. */
internal fun draw22c(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    val ym = YearMonth.from(s.today)
    d.text(Fmt.MONTHS[ym.monthValue - 1], 12f, 10f, 12f, p.acc, 600, lh = 12f)
    d.text(ym.year.toString(), d.w - 12f, 10f, 10.5f, p.mute, 400, lh = 12f, align = Paint.Align.RIGHT)
    d.miniMonth(s, ym, 9f, 26f, d.w - 18f, d.h - 8f, 10.5f)
}

/** 2 × 2 D: next event with time, title, calendar and remaining time. */
internal fun draw22d(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    d.text("NÄCHSTER TERMIN", 16f, 14f, 10.5f, p.mute, 600, lh = 10.5f, ls = 0.08f, maxW = d.w - 32f)
    val next = s.nextTimed(2)
    val o = next.firstOrNull()
    if (o == null) {
        d.text("Nichts mehr geplant", 16f, 40f, 13f, p.mute, lh = 16f, maxW = d.w - 32f)
        return
    }
    d.text(Fmt.time(o.startMin), 16f, 25f, 36f, p.acc, 400, lh = 38f, ls = -0.02f)
    val titleH = d.block(o.title, 16f, 63f, d.w - 32f, 14f, 500, p.fg, 2)
    val metaY = 63f + titleH + 6f
    d.circle(18.5f, metaY + 7f, 2.5f, d.calColor(o))
    val meta = when (o.date) {
        s.today -> if (o.startMin <= s.nowMin) "jetzt · bis ${Fmt.time(o.endMin)}" else "${o.ev.calName} · ${Fmt.inMinutes(o.startMin - s.nowMin)}"
        s.today.plusDays(1) -> "Morgen · ${o.ev.calName}"
        else -> "${Fmt.dayShort(o.date)} · ${o.ev.calName}"
    }
    d.text(meta, 26f, metaY, 11f, p.mute, 400, lh = 14f, maxW = d.w - 26f - 12f)
    val after = next.getOrNull(1)
    if (after != null) {
        val ty = d.h - 12f - 14f
        d.line(16f, ty - 5f, d.w - 16f, ty - 5f, p.line)
        val day = if (after.date == s.today) "" else "${Fmt.WD_SHORT[Fmt.dow(after.date)]} "
        d.text("Danach $day${Fmt.time(after.startMin)} ${after.title}", 16f, ty, 11f, p.mute, 400, lh = 14f, maxW = d.w - 32f)
    }
}

/** 2 × 2 E: week band with event dots and the next events below. */
internal fun draw22e(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    val days = if (s.cfg.rollingWeek) s.today to s.today.plusDays(6) else {
        val first = s.today.minusDays(if (s.mondayFirst) (s.today.dayOfWeek.value - 1).toLong() else (s.today.dayOfWeek.value % 7).toLong())
        first to first.plusDays(6)
    }
    d.text(Fmt.MONTHS[s.today.monthValue - 1], 12f, 10f, 11f, p.acc, 600, lh = 11f)
    val k1 = Fmt.kw(days.first)
    val k2 = Fmt.kw(days.second)
    d.text(if (k1 == k2) "KW $k1" else "KW $k1–$k2", d.w - 12f, 10f, 11f, p.mute, 400, lh = 11f, align = Paint.Align.RIGHT)
    val sh = d.weekStrip(s, 8f, 26f, d.w - 16f, false)
    val list = s.upcoming().filter { !it.allDay }
    val top = 26f + sh + 7f
    val n = minOf(list.size, 3, ((d.h - 10f - top + 3f) / 19f).toInt().coerceAtLeast(0))
    if (n == 0) {
        d.text("Keine Termine mehr", 12f, top, 11.5f, p.mute, lh = 16f)
        return
    }
    list.take(n).forEachIndexed { i, o -> d.eventLine(12f, top + i * 19f, d.w - 24f, o, s) }
}

/** 2 × 2 F: days until an event of your choice. */
internal fun draw22f(d: Dc, s: Snap) {
    val p = d.pal
    val k = k(d)
    d.cardGradient(withAlpha(p.accC, p.alpha), withAlpha(p.bgSolid, p.alpha))
    d.text("COUNTDOWN", 16f, 14f, 10.5f, p.mute, 600, lh = 10.5f, ls = 0.08f)
    val days = ChronoUnit.DAYS.between(s.today, s.cfg.cdDate).toInt()
    val big = 64f * k
    when {
        days > 0 -> {
            d.text(days.toString(), 14f, 30f, big, p.acc, 700, lh = big, ls = -0.05f)
            d.text(if (days == 1) "Tag bis" else "Tage bis", 16f, 30f + big + 2f, 13f, p.mute, 400, lh = 16f)
        }
        days == 0 -> d.text("Heute", 14f, 36f, 44f * k, p.acc, 700, lh = 50f * k, ls = -0.04f)
        else -> d.text("Vorbei", 14f, 36f, 40f * k, p.mute, 700, lh = 46f * k, ls = -0.03f)
    }
    d.text(s.cfg.cdName, 16f, 30f + big + 18f, 17f, p.fg, 500, lh = 20f, maxW = d.w - 32f)
    d.text(Fmt.date(s.cfg.cdDate), 16f, d.h - 14f - 13f, 11f, p.mute, 400, lh = 13f)
}
