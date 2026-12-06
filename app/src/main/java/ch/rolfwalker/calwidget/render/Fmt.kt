package ch.rolfwalker.calwidget.render

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.IsoFields
import java.util.Locale

/** Swiss German texts. Own tables instead of ICU so that "So" never turns into "So." on some devices. */
object Fmt {
    val WD_SHORT = arrayOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
    val WD_LONG = arrayOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")
    val WD_LETTER = arrayOf("M", "D", "M", "D", "F", "S", "S")
    val MONTHS = arrayOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")
    val MON_SHORT = arrayOf("Jan", "Feb", "Mär", "Apr", "Mai", "Jun", "Jul", "Aug", "Sep", "Okt", "Nov", "Dez")

    fun dow(d: LocalDate) = d.dayOfWeek.value - 1
    fun time(min: Int) = String.format(Locale.ROOT, "%02d:%02d", (min / 60) % 24, min % 60)
    fun date(d: LocalDate) = String.format(Locale.ROOT, "%02d.%02d.%04d", d.dayOfMonth, d.monthValue, d.year)
    fun dayShort(d: LocalDate) = String.format(Locale.ROOT, "%s %02d.%02d.", WD_SHORT[dow(d)], d.dayOfMonth, d.monthValue)
    fun kw(d: LocalDate) = d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
    fun monthYear(m: YearMonth) = "${MONTHS[m.monthValue - 1]} ${m.year}"

    /** "in 50 Min", "in 2 Std", "in 2 Std 5 Min". */
    fun inMinutes(m: Int): String = when {
        m < 1 -> "jetzt"
        m < 60 -> "in $m Min"
        m % 60 == 0 -> "in ${m / 60} Std"
        else -> "in ${m / 60} Std ${m % 60} Min"
    }

    /** Weekday letters in the order of the week, starting at [mondayFirst]. */
    fun letters(mondayFirst: Boolean) = if (mondayFirst) WD_LETTER else arrayOf("S", "M", "D", "M", "D", "F", "S")
    fun shorts(mondayFirst: Boolean) = if (mondayFirst) WD_SHORT else arrayOf("So", "Mo", "Di", "Mi", "Do", "Fr", "Sa")

    /** The weeks that cover [ym], each with seven dates. */
    fun weeks(ym: YearMonth, mondayFirst: Boolean): List<List<LocalDate>> {
        val first = ym.atDay(1)
        val start = first.minusDays(((first.dayOfWeek.value - (if (mondayFirst) DayOfWeek.MONDAY else DayOfWeek.SUNDAY).value + 7) % 7).toLong())
        val out = ArrayList<List<LocalDate>>()
        var d = start
        while (!d.isAfter(ym.atEndOfMonth())) {
            out += (0..6).map { d.plusDays(it.toLong()) }
            d = d.plusDays(7)
        }
        return out
    }
}
