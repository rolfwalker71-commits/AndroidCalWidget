package ch.rolfwalker.calwidget.render

import android.graphics.Paint
import ch.rolfwalker.calwidget.data.Occ
import java.time.LocalDate
import java.time.YearMonth

internal fun fade(c: Int) = withAlpha(c, 115)

internal fun Occ.timeText() = if (allDay) "ganztägig" else Fmt.time(startMin)

internal fun Dc.calColor(o: Occ) = pal.cal(o.ev.color)

/** One line "▌14:00 Title": coloured bar, time in grey, title. Height 16. */
internal fun Dc.eventLine(x: Float, y: Float, maxW: Float, o: Occ, s: Snap, size: Float = 11.5f, dim: Boolean = false) {
    val fgc = if (dim) fade(pal.fg) else pal.fg
    val muc = if (dim) fade(pal.mute) else pal.mute
    bar(x, y, 16f, if (dim) fade(calColor(o)) else calColor(o))
    var tx = x + 9f
    var room = maxW - 9f
    if (!o.allDay) {
        val tw = text(Fmt.time(o.startMin), tx, y, size, muc, 400, lh = 16f)
        tx += tw + 4f
        room -= tw + 4f
    }
    text(o.title, tx, y, size, fgc, 400, lh = 16f, maxW = room)
}

/** Distinct calendar colours of a day, at most [max]. */
internal fun Dc.dayDots(s: Snap, d: LocalDate, max: Int = 3): List<Int> =
    s.on(d).distinctBy { it.ev.calId }.take(max).map { calColor(it) }

internal fun Dc.dots(cx: Float, cy: Float, colors: List<Int>, r: Float, gap: Float) {
    val n = colors.size
    colors.forEachIndexed { i, c -> circle(cx + (i - (n - 1) / 2f) * gap, cy, r, c) }
}

/** Weekday letters and the day grid of a month. Returns the bottom edge. */
internal fun Dc.miniMonth(s: Snap, ym: YearMonth, left: Float, top: Float, width: Float, bottom: Float, numSize: Float, outlineSelected: Boolean = false): Float {
    val weeks = Fmt.weeks(ym, s.mondayFirst)
    val cw = width / 7f
    val wdH = 14f
    val rowH = ((bottom - top - wdH) / weeks.size).coerceIn(14.5f, 20f)
    Fmt.letters(s.mondayFirst).forEachIndexed { i, l ->
        text(l, left + cw * i + cw / 2f, top, 9f, pal.mute, 500, lh = wdH, align = Paint.Align.CENTER)
    }
    weeks.forEachIndexed { r, week ->
        week.forEachIndexed { c, d ->
            val cx = left + cw * c + cw / 2f
            val ry = top + wdH + rowH * r
            val other = d.monthValue != ym.monthValue
            val isToday = d == s.today
            val rad = minOf(8.5f, rowH / 2f)
            if (isToday) circle(cx, ry + rowH / 2f, rad, pal.acc)
            if (outlineSelected && !other && d == s.selected && !isToday) arc(cx, ry + rowH / 2f, rad - 0.75f, pal.acc, 1.5f)
            val col = when {
                isToday -> pal.onAcc
                other -> withAlpha(pal.mute, 120)
                else -> pal.fg
            }
            text(d.dayOfMonth.toString(), cx, ry, numSize, col, if (isToday) 500 else 400, lh = rowH, align = Paint.Align.CENTER)
        }
    }
    return top + wdH + rowH * weeks.size
}

/** Seven days with event dots. [big] is the 4 × 2 size. Returns the height. */
internal fun Dc.weekStrip(s: Snap, left: Float, top: Float, width: Float, big: Boolean): Float {
    val days = if (s.cfg.rollingWeek) (0..6).map { s.today.plusDays(it.toLong()) } else {
        val first = s.today.minusDays(if (s.mondayFirst) (s.today.dayOfWeek.value - 1).toLong() else (s.today.dayOfWeek.value % 7).toLong())
        (0..6).map { first.plusDays(it.toLong()) }
    }
    val gap = if (big) 3f else 1f
    val tw = (width - gap * 6) / 7f
    val rad = if (big) 16f else 10f
    val padTop = if (big) 6f else 3f
    val letterH = if (big) 12f else 11f
    val numH = if (big) 22f else 16f
    val numSize = if (big) 17f else 12f
    val letterSize = if (big) 10f else 9f
    val dotsH = 4f
    val height = padTop + letterH + (if (big) 2f else 1f) + numH + (if (big) 2f else 1f) + dotsH + (if (big) 6f else 4f)
    days.forEachIndexed { i, d ->
        val x = left + i * (tw + gap)
        val cx = x + tw / 2f
        val isToday = d == s.today
        if (isToday) rr(x, top, x + tw, top + height, rad, pal.acc)
        val letter = Fmt.WD_LETTER[Fmt.dow(d)]
        text(letter, cx, top + padTop, letterSize, if (isToday) withAlpha(pal.onAcc, 220) else pal.mute, 400, lh = letterH, align = Paint.Align.CENTER)
        val ny = top + padTop + letterH + (if (big) 2f else 1f)
        text(d.dayOfMonth.toString(), cx, ny, numSize, if (isToday) pal.onAcc else pal.fg, 500, lh = numH, align = Paint.Align.CENTER)
        val colors = dayDots(s, d).map { if (isToday) withAlpha(pal.onAcc, 230) else it }
        dots(cx, ny + numH + (if (big) 2f else 1f) + dotsH / 2f, colors, 2f, if (big) 6f else 5.5f)
    }
    return height
}

internal const val BTN = 30f

/** The round header buttons of the 4 × 4 widgets, anchored top right (same spot as the click areas). */
internal fun Dc.navButtons(nav: Nav) {
    val y = 12f
    val plusX = w - 12f - BTN
    val nextX = plusX - 8f - BTN
    val prevX = nextX - 8f - BTN
    // + button
    circle(plusX + BTN / 2, y + BTN / 2, BTN / 2, pal.acc)
    val pcx = plusX + BTN / 2
    val pcy = y + BTN / 2
    line(pcx - 6f, pcy, pcx + 6f, pcy, pal.onAcc, 2f)
    line(pcx, pcy - 6f, pcx, pcy + 6f, pal.onAcc, 2f)
    when (nav) {
        Nav.Month, Nav.Days3 -> {
            circle(nextX + BTN / 2, y + BTN / 2, BTN / 2, pal.surf)
            circle(prevX + BTN / 2, y + BTN / 2, BTN / 2, pal.surf)
            val c1 = nextX + BTN / 2
            val c2 = prevX + BTN / 2
            line(c1 - 2.5f, pcy - 5f, c1 + 2.5f, pcy, pal.fg, 2f); line(c1 + 2.5f, pcy, c1 - 2.5f, pcy + 5f, pal.fg, 2f)
            line(c2 + 2.5f, pcy - 5f, c2 - 2.5f, pcy, pal.fg, 2f); line(c2 - 2.5f, pcy, c2 + 2.5f, pcy + 5f, pal.fg, 2f)
        }
        Nav.Menu -> {
            circle(nextX + BTN / 2, y + BTN / 2, BTN / 2, pal.surf)
            val c1 = nextX + BTN / 2
            for (dy in listOf(-6f, 0f, 6f)) circle(c1, pcy + dy, 1.7f, pal.fg)
        }
        Nav.None, Nav.MiniMonth -> {}
    }
}

/** Header of the 4 × 4 widgets: title on the left, buttons on the right. */
internal fun Dc.header(title: String, nav: Nav) {
    val buttonsW = when (nav) {
        Nav.Month, Nav.Days3 -> BTN * 3 + 16f
        Nav.Menu -> BTN * 2 + 8f
        Nav.None, Nav.MiniMonth -> 0f
    }
    text(title, 16f, 12f, 17f, pal.fg, 500, lh = BTN, maxW = w - 16f - 12f - buttonsW - 8f)
    navButtons(nav)
}
