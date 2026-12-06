package ch.rolfwalker.calwidget.render

import android.graphics.Paint

/** 4 × 2 A: date on the left, today's events on the right. */
internal fun draw42a(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    d.text(Fmt.WD_LONG[Fmt.dow(s.today)].uppercase(), 16f, 14f, 11f, p.red, 600, lh = 11f, ls = 0.09f)
    d.text(s.today.dayOfMonth.toString(), 14f, 30f, 52f, p.fg, 700, lh = 52f, ls = -0.04f)
    d.text("${Fmt.MON_SHORT[s.today.monthValue - 1]} ${s.today.year}", 16f, d.h - 12f - 13f, 11f, p.mute, 400, lh = 13f)
    d.line(92f, 10f, 92f, d.h - 10f, p.line)

    val x0 = 104f
    val x1 = d.w - 14f
    val tomorrow = s.on(s.today.plusDays(1)).size
    val rows = ((d.h - 20f - 19f) / 28f).toInt().coerceAtLeast(1)
    var source = s.on(s.today)
    if (source.size > rows) source = source.filter { !s.isPast(it) }
    val shown = source.take(rows)
    val footer = when {
        source.size > rows -> "+ ${source.size - rows} weitere"
        tomorrow > 0 -> "Morgen: $tomorrow Termin${if (tomorrow > 1) "e" else ""}"
        else -> null
    }
    val total = (if (shown.isEmpty()) 25f else shown.size * 25f + (shown.size - 1) * 3f) + (if (footer != null) 3f + 16f else 0f)
    var y = 10f + ((d.h - 20f) - total) / 2f
    if (shown.isEmpty()) {
        d.text("Keine Termine heute", x0 + 11f, y, 13f, p.mute, lh = 25f)
        y += 25f
    }
    for (o in shown) {
        val dim = s.isPast(o)
        d.bar(x0, y + 3.5f, 18f, if (dim) fade(d.calColor(o)) else d.calColor(o))
        val tm = o.timeText()
        val tw = d.textW(tm, 11f)
        d.text(tm, x1, y, 11f, if (dim) fade(p.mute) else p.mute, 400, lh = 25f, align = Paint.Align.RIGHT)
        d.text(o.title, x0 + 11f, y, 13f, if (dim) fade(p.fg) else p.fg, 400, lh = 25f, maxW = x1 - tw - 6f - (x0 + 11f))
        y += 28f
    }
    if (footer != null) d.text(footer, x0 + 11f, y - 3f + 3f, 11f, p.mute, lh = 16f)
}

private fun Dc.col42b(s: Snap, x: Float, width: Float, label: String, red: Boolean, date: String, list: List<ch.rolfwalker.calwidget.data.Occ>) {
    text(label.uppercase(), x, 14f, 10.5f, if (red) pal.red else pal.mute, 600, lh = 14f, ls = 0.08f)
    text(date, x + width, 14f, 11f, pal.mute, 400, lh = 14f, align = Paint.Align.RIGHT)
    val max = ((h - 34f - 10f + 6f) / 34f).toInt().coerceIn(1, 3)
    if (list.isEmpty()) {
        text("Keine Termine", x, 34f, 12f, pal.mute, lh = 28f)
        return
    }
    var y = 34f
    for (o in list.take(max)) {
        bar(x, y, 28f, calColor(o))
        text(o.timeText(), x + 10f, y, 10.5f, pal.mute, 400, lh = 13f, maxW = width - 10f)
        text(o.title, x + 10f, y + 13f, 12.5f, pal.fg, 500, lh = 15f, maxW = width - 10f)
        y += 34f
    }
}

/** 4 × 2 B: today and tomorrow in two columns. */
internal fun draw42b(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    val mid = d.w / 2f
    d.line(mid, 14f, mid, d.h - 12f, p.line)
    d.col42b(s, 16f, mid - 14f - 16f, "Heute", true, Fmt.dayShort(s.today), s.upcoming())
    val t = s.today.plusDays(1)
    d.col42b(s, mid + 14f, d.w - 16f - (mid + 14f), "Morgen", false, Fmt.dayShort(t), s.on(t))
}

/** 4 × 2 C: seven-day strip and the next four events. */
internal fun draw42c(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    val sh = d.weekStrip(s, 12f, 12f, d.w - 24f, true)
    val top = 12f + sh + 10f
    val rows = ((d.h - top - 10f + 6f) / 34f).toInt().coerceIn(1, 3)
    val items = ArrayList<ch.rolfwalker.calwidget.data.Occ>()
    items += s.upcoming().filter { !it.allDay }
    for (i in 1..7) items += s.on(s.today.plusDays(i.toLong()))
    val colW = (d.w - 32f - 16f) / 2f
    if (items.isEmpty()) {
        d.text("Keine Termine in den nächsten Tagen", 16f, top, 12f, p.mute, lh = 28f)
        return
    }
    items.take(rows * 2).forEachIndexed { i, o ->
        val x = 16f + (i % 2) * (colW + 16f)
        val y = top + (i / 2) * 34f
        d.bar(x, y, 28f, d.calColor(o))
        val day = when (o.date) {
            s.today -> "Heute"
            else -> Fmt.WD_SHORT[Fmt.dow(o.date)]
        }
        d.text("$day ${o.timeText()}", x + 10f, y, 10.5f, p.mute, 400, lh = 13f, maxW = colW - 10f)
        d.text(o.title, x + 10f, y + 13f, 12.5f, p.fg, 500, lh = 15f, maxW = colW - 10f)
    }
}

/** Size and position of the two small month buttons of 4 × 2 D (the click areas use the same numbers). */
internal const val MINI_BTN = 22f
internal const val MINI_PREV_X = 106f
internal const val MINI_NEXT_X = 130f
internal const val MINI_BTN_Y = 5f

/** 4 × 2 D: mini month with back/forward buttons on the left, the events of the day on the right. */
internal fun draw42d(d: Dc, s: Snap) {
    val p = d.pal
    d.card()
    val ym = s.month
    val mw = d.text(Fmt.MONTHS[ym.monthValue - 1], 14f, 10f, 12f, p.acc, 600, lh = 12f, maxW = 70f)
    if (14f + mw + 4f + d.textW(ym.year.toString(), 10.5f) <= MINI_PREV_X - 2f) d.text(ym.year.toString(), 14f + mw + 4f, 10f, 10.5f, p.mute, 400, lh = 12f)
    // back / forward
    for ((x, dir) in listOf(MINI_PREV_X to -1, MINI_NEXT_X to 1)) {
        val cx = x + MINI_BTN / 2f
        val cy = MINI_BTN_Y + MINI_BTN / 2f
        d.circle(cx, cy, MINI_BTN / 2f, p.surf)
        d.line(cx - dir * 2f, cy - 4.5f, cx + dir * 2f, cy, p.fg, 1.8f)
        d.line(cx + dir * 2f, cy, cx - dir * 2f, cy + 4.5f, p.fg, 1.8f)
    }
    d.miniMonth(s, ym, 10f, 30f, 140f, d.h - 8f, 10f, outlineSelected = s.cfg.offset != 0)
    d.line(158f, 12f, 158f, d.h - 12f, p.line)

    val x0 = 170f
    val x1 = d.w - 14f
    val per = ((d.h - 24f - 30f) / 20f / 2f).toInt().coerceIn(1, 3)
    val first = s.selected
    val second = first.plusDays(1)
    val live = first == s.today
    val firstList = (if (live) s.upcoming() else s.on(first)).take(per)
    val secondList = s.on(second).take(per)
    val sectionH = 15f
    val total = 2 * sectionH + (maxOf(firstList.size, 1) + maxOf(secondList.size, 1)) * 20f
    var y = (d.h - total) / 2f
    fun section(label: String, red: Boolean, list: List<ch.rolfwalker.calwidget.data.Occ>) {
        d.text(label, x0, y, 10.5f, if (red) p.red else p.mute, 600, lh = 11f, ls = 0.08f)
        y += sectionH
        if (list.isEmpty()) {
            d.text("Keine Termine", x0 + 9f, y, 11.5f, p.mute, lh = 16f)
            y += 20f
        }
        for (o in list) {
            d.eventLine(x0, y, x1 - x0, o, s)
            y += 20f
        }
    }
    section(if (live) "HEUTE" else Fmt.dayShort(first).uppercase(), live, firstList)
    section(if (second == s.today.plusDays(1)) "MORGEN" else Fmt.dayShort(second).uppercase(), false, secondList)
}
