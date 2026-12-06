package ch.rolfwalker.calwidget.render

import android.graphics.Paint
import ch.rolfwalker.calwidget.data.Occ
import java.time.LocalDate
import java.time.YearMonth

/** 4 × 4 A: month with calendar weeks and dots, the selected day's events below. */
internal fun draw44a(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    d.header(Fmt.monthYear(s.month), Nav.Month)
    val weeks = Fmt.weeks(s.month, s.mondayFirst)
    val n = weeks.size
    val left = 8f
    val kwW = 20f
    val cw = (d.w - 10f - left - kwW) / 7f
    Fmt.letters(s.mondayFirst).forEachIndexed { i, l ->
        d.text(l, left + kwW + cw * i + cw / 2f, 48f, 9.5f, p.mute, 500, lh = 18f, align = Paint.Align.CENTER)
    }
    val y0 = 66f
    val rowH = ((d.h - y0 - 118f) / n).coerceIn(24f, 40f)
    weeks.forEachIndexed { r, week ->
        val ry = y0 + r * rowH
        d.text(Fmt.kw(week[3]).toString(), left + kwW / 2f, ry, 9f, withAlpha(p.mute, 200), 400, lh = rowH, align = Paint.Align.CENTER)
        week.forEachIndexed { c, day ->
            val cx = left + kwW + cw * c + cw / 2f
            val other = day.monthValue != s.month.monthValue
            val isToday = day == s.today
            val sel = day == s.selected && s.cfg.offset != 0
            if (isToday) d.circle(cx, ry + 11f, 10f, p.acc)
            if (sel) d.arc(cx, ry + 11f, 9.5f, p.acc, 1.5f)
            val col = when {
                isToday -> p.onAcc
                other -> withAlpha(p.mute, 140)
                else -> p.fg
            }
            d.text(day.dayOfMonth.toString(), cx, ry + 1f, 11.5f, col, if (isToday) 500 else 400, lh = 20f, align = Paint.Align.CENTER)
            val colors = d.dayDots(s, day).map { if (other) withAlpha(it, 140) else it }
            d.dots(cx, ry + 24.5f, colors, 2f, 6f)
        }
    }
    val divY = y0 + n * rowH + 6f
    d.line(12f, divY, d.w - 12f, divY, p.line)
    val day = s.selected
    d.text("${Fmt.WD_LONG[Fmt.dow(day)]}, ${Fmt.date(day)}", 12f, divY + 8f, 12f, p.fg, 600, lh = 12f)
    val list = s.on(day)
    d.text(if (list.isEmpty()) "Keine Termine" else "${list.size} Termin${if (list.size > 1) "e" else ""}", d.w - 12f, divY + 8f, 12f, p.mute, 400, lh = 12f, align = Paint.Align.RIGHT)
    var y = divY + 8f + 12f + 6f
    val rows = ((d.h - 10f - y) / 24f).toInt().coerceAtLeast(0)
    val shown = if (list.size > rows && rows > 0) rows - 1 else minOf(list.size, rows)
    for (o in list.take(shown)) {
        d.bar(12f, y + 3f, 15f, d.calColor(o))
        val tm = o.timeText()
        val tw = d.textW(tm, 11f)
        d.text(tm, d.w - 12f, y, 11f, p.mute, 400, lh = 21f, align = Paint.Align.RIGHT)
        d.text(o.title, 23f, y, 12.5f, p.fg, 400, lh = 21f, maxW = d.w - 12f - tw - 6f - 23f)
        y += 24f
    }
    if (list.size > shown && rows > 0) d.text("+ ${list.size - shown} weitere", 23f, y, 11f, p.mute, lh = 21f)
}

/** 4 × 4 B: agenda grouped by day. */
internal fun draw44b(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    d.header("Agenda", Nav.Menu)
    val bottom = d.h - 10f
    var y = 48f
    for (i in 0..30) {
        val day = s.today.plusDays(i.toLong())
        val evs = if (i == 0) s.upcoming() else s.on(day)
        if (evs.isEmpty() && i > 0) continue
        if (y + 25f + 22f > bottom) break
        val label = s.dayLabel(day).uppercase()
        val lw = d.text(label, 16f, y + 7f, 11f, if (i == 0) p.red else p.fg, 600, lh = 11f, ls = 0.07f)
        d.text(Fmt.dayShort(day), 16f + lw + 8f, y + 7f, 11f, p.mute, 400, lh = 11f)
        d.line(16f, y + 21f, d.w - 16f, y + 21f, p.line)
        y += 25f
        if (evs.isEmpty()) {
            d.text("Keine Termine mehr", 27f, y, 12.5f, p.mute, lh = 22f)
            y += 22f
            continue
        }
        val fit = ((bottom - y) / 22f).toInt()
        var shown = minOf(evs.size, 3, fit)
        val more = evs.size - shown
        if (more > 0 && (fit - shown) * 22f < 14f && shown > 1) shown -= 1
        for (o in evs.take(shown)) {
            d.bar(16f, y + 3f, 16f, d.calColor(o))
            d.text(if (o.allDay) "ganzt." else Fmt.time(o.startMin), 27f, y, 11.5f, p.mute, 400, lh = 22f)
            d.text(o.title, 65f, y, 13f, p.fg, 400, lh = 22f, maxW = d.w - 16f - 65f)
            y += 22f
        }
        if (evs.size > shown) {
            d.text("+ ${evs.size - shown} weitere", 27f, y, 11f, p.mute, lh = 14f)
            y += 14f
        }
    }
}

/** Splits overlapping events of one day into lanes. */
private fun lanes(list: List<Occ>): Map<Occ, Pair<Int, Int>> {
    val out = HashMap<Occ, Pair<Int, Int>>()
    val sorted = list.sortedWith(compareBy({ it.startMin }, { it.endMin }))
    var cluster = ArrayList<Occ>()
    var clusterEnd = -1
    fun flush() {
        if (cluster.isEmpty()) return
        val ends = ArrayList<Int>()
        val laneOf = HashMap<Occ, Int>()
        for (o in cluster) {
            var l = ends.indexOfFirst { it <= o.startMin }
            if (l < 0) { ends += o.endMin; l = ends.size - 1 } else ends[l] = o.endMin
            laneOf[o] = l
        }
        for (o in cluster) out[o] = laneOf.getValue(o) to ends.size
        cluster = ArrayList()
    }
    for (o in sorted) {
        if (cluster.isNotEmpty() && o.startMin >= clusterEnd) flush()
        cluster += o
        clusterEnd = maxOf(clusterEnd, o.endMin)
    }
    flush()
    return out
}

/** 4 × 4 C: three days as a time grid. */
internal fun draw44c(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    val anchor = s.today.plusDays(3L * s.cfg.offset)
    d.header(Fmt.monthYear(YearMonth.from(anchor)), Nav.Days3)
    val days = (0..2).map { anchor.plusDays(it.toLong()) }
    val gl = 36f
    val gr = d.w - 12f
    val cw = (gr - gl) / 3f
    // day headers
    days.forEachIndexed { i, day ->
        val cx = gl + cw * i + cw / 2f
        val isToday = day == s.today
        d.text(Fmt.WD_SHORT[Fmt.dow(day)].uppercase(), cx, 50f, 10f, if (isToday) p.acc else p.mute, 500, lh = 10f, ls = 0.06f, align = Paint.Align.CENTER)
        if (isToday) d.circle(cx, 75f, 13f, p.acc)
        d.text(day.dayOfMonth.toString(), cx, 62f, 15f, if (isToday) p.onAcc else p.fg, 500, lh = 26f, align = Paint.Align.CENTER)
    }
    // all-day row
    days.forEachIndexed { i, day ->
        val a = s.on(day).firstOrNull { it.allDay } ?: return@forEachIndexed
        val x = gl + cw * i
        d.rr(x + 2f, 90f, x + cw - 2f, 106f, 4f, d.calColor(a))
        d.text(a.title, x + 7f, 90f, 9.5f, p.bgSolid, 500, lh = 16f, maxW = cw - 14f)
    }
    val gridTop = 110f
    val hours = 13
    val hp = (d.h - gridTop - 10f) / hours
    for (i in 0..hours) d.line(gl, gridTop + i * hp, gr, gridTop + i * hp, p.line)
    for (i in 0..3) d.line(gl + cw * i, gridTop, gl + cw * i, gridTop + hours * hp, p.line)
    for (hr in 8..20 step 2) d.text(String.format("%02d", hr), gl - 5f, gridTop + (hr - 8) * hp - 5f, 9f, p.mute, 400, lh = 10f, align = Paint.Align.RIGHT)
    fun y(min: Int) = gridTop + ((min / 60f).coerceIn(8f, 21f) - 8f) * hp
    days.forEachIndexed { i, day ->
        val x = gl + cw * i
        val timed = s.on(day).filter { !it.allDay && it.endMin > 8 * 60 && it.startMin < 21 * 60 }
        val lane = lanes(timed)
        for (o in timed) {
            val (ln, cnt) = lane.getValue(o)
            val top = y(o.startMin)
            val hgt = maxOf(y(o.endMin) - top - 1f, 10f)
            val lw = (cw - 4f) / cnt
            val l = x + 2f + ln * lw
            var col = d.calColor(o)
            if (s.isPast(o)) col = withAlpha(col, 130)
            d.rr(l, top, l + lw - (if (cnt > 1) 1f else 0f), top + hgt, 4f, col)
            if (hgt >= 14f) d.text(o.title, l + 4f, top + 1f, 9.5f, p.bgSolid, 500, lh = 12f, maxW = lw - 8f)
        }
        if (day == s.today && s.nowMin in (8 * 60)..(21 * 60)) {
            val ny = y(s.nowMin)
            d.rr(x - 3f, ny - 1f, x + cw, ny + 1f, 1f, p.red)
            d.circle(x, ny, 3f, p.red)
        }
    }
}

/** 4 × 4 D: month grid with event chips. */
internal fun draw44d(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    d.header(Fmt.monthYear(s.month), Nav.Month)
    val weeks = Fmt.weeks(s.month, s.mondayFirst)
    val left = 8f
    val cw = (d.w - 16f) / 7f
    Fmt.shorts(s.mondayFirst).forEachIndexed { i, l ->
        d.text(l.uppercase(), left + cw * i + cw / 2f, 48f, 9.5f, p.mute, 500, lh = 16f, ls = 0.05f, align = Paint.Align.CENTER)
    }
    val y0 = 64f
    val rowH = (d.h - y0 - 10f) / weeks.size
    val maxChips = ((rowH - 3f - 16f - 2f - 2f) / 12.5f).toInt().coerceIn(1, 5)
    weeks.forEachIndexed { r, week ->
        val ry = y0 + r * rowH
        d.line(left, ry, d.w - 8f, ry, p.line)
        week.forEachIndexed { c, day ->
            val x = left + cw * c
            val cx = x + cw / 2f
            val other = day.monthValue != s.month.monthValue
            val isToday = day == s.today
            if (isToday) d.circle(cx, ry + 3f + 8f, 8f, p.acc)
            d.text(
                day.dayOfMonth.toString(), cx, ry + 3f, 10.5f,
                if (isToday) p.onAcc else if (other) withAlpha(p.mute, 140) else p.fg, if (isToday) 500 else 400, lh = 16f, align = Paint.Align.CENTER,
            )
            val evs = s.on(day)
            val chips = if (evs.size > maxChips && maxChips >= 2) maxChips - 1 else minOf(evs.size, maxChips)
            var cy = ry + 3f + 16f + 2f
            for (o in evs.take(chips)) {
                var col = d.calColor(o)
                if (other) col = withAlpha(col, 140)
                d.rr(x + 1f, cy, x + cw - 1f, cy + 11f, 3f, col)
                d.text(o.title, x + 4f, cy, 8.5f, p.bgSolid, 500, lh = 11f, maxW = cw - 8f)
                cy += 12.5f
            }
            if (evs.size > chips && maxChips >= 2) d.text("+${evs.size - chips}", x + 4f, cy, 8.5f, p.mute, 400, lh = 11f)
        }
    }
}
