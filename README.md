# CalWidget

Kalender-Widgets für Android: 14 Layouts in drei Grössen (2×2, 4×2, 4×4). Du wählst in der App, welche Kalender des
Geräts erscheinen; jedes Widget kann eigene Kalender, ein eigenes Design (Hell, Dunkel, Dynamisch) und eine eigene
Deckkraft haben. Die App aktualisiert sich selbst aus den GitHub-Releases.

| Grösse | Layouts |
|---|---|
| 2×2 | Klassisch, Datum pur, Monat, Nächster Termin, Wochenband, Countdown |
| 4×2 | Agenda, Heute und Morgen, Wochenstreifen, Monat und Agenda (mit Blättern) |
| 4×4 | Monat und Agenda, Agenda, 3-Tage-Zeitraster, Monatsraster |

Die Kalenderdaten bleiben auf dem Gerät (Berechtigung «Kalender lesen»). Termine anlegen und öffnen übernimmt die
Kalender-App des Geräts.

Bauen: `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew assembleDebug`. Release: `sh scripts/release.sh`.
