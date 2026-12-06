package ch.rolfwalker.calwidget.render

enum class Size(val label: String, val cols: Int, val rows: Int, val refW: Float, val refH: Float) {
    S22("2 × 2", 2, 2, 160f, 160f),
    S42("4 × 2", 4, 2, 328f, 160f),
    S44("4 × 4", 4, 4, 328f, 328f),
}

/** Buttons in the header of the big widgets (drawn in the bitmap, click areas laid over it). */
enum class Nav { None, Month, Days3, Menu, MiniMonth }

class Variant(val id: String, val size: Size, val name: String, val blurb: String, val nav: Nav = Nav.None)

object Variants {
    val all = listOf(
        Variant("22a", Size.S22, "Klassisch", "Wochentag in Rot, grosse Tageszahl, darunter die nächsten Termine."),
        Variant("22b", Size.S22, "Datum pur", "Nur Datum, Monat und Kalenderwoche auf Akzentfläche."),
        Variant("22c", Size.S22, "Monat", "Kompakter Monat, heute markiert."),
        Variant("22d", Size.S22, "Nächster Termin", "Uhrzeit gross, dazu Titel, Kalender und Restzeit."),
        Variant("22e", Size.S22, "Wochenband", "Sieben Tage mit Terminpunkten, darunter die nächsten Termine."),
        Variant("22f", Size.S22, "Countdown", "Tage bis zu einem Ereignis deiner Wahl."),
        Variant("42a", Size.S42, "Agenda", "Datum links, heutige Termine rechts."),
        Variant("42b", Size.S42, "Heute und Morgen", "Zwei Spalten mit je bis zu drei Terminen."),
        Variant("42c", Size.S42, "Wochenstreifen", "Sieben Tage mit Terminpunkten, darunter die nächsten Termine."),
        Variant("42d", Size.S42, "Monat und Agenda", "Mini-Monat zum Blättern links, Termine rechts.", Nav.MiniMonth),
        Variant("44a", Size.S44, "Monat und Agenda", "Monat mit Kalenderwochen, darunter die Termine des Tages.", Nav.Month),
        Variant("44b", Size.S44, "Agenda", "Termine nach Tagen gruppiert.", Nav.Menu),
        Variant("44c", Size.S44, "3-Tage-Zeitraster", "Ganztägige Termine oben, darunter das Zeitraster.", Nav.Days3),
        Variant("44d", Size.S44, "Monatsraster", "Der Monat als Raster mit Terminen in Kalenderfarbe.", Nav.Month),
    )

    fun of(size: Size) = all.filter { it.size == size }
    fun byId(id: String) = all.first { it.id == id }
}
