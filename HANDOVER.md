# CalWidget – Übergabe

Stand: 06.12.2026 22:00

## Ziel
Android-App mit vielen Kalender-Widgets (2×2, 4×2, 4×4), Kalenderauswahl in der App und Selbst-Update über
GitHub-Releases. Repo: https://github.com/rolfwalker71-commits/AndroidCalWidget, lokal
`/Volumes/INT_SSD_VOL2/DEVELOPMENT/Android/AndroidCalWidget`. Dauerhaftes steht in `CLAUDE.md`, Mockups in `mockups/index.html`.

## Erledigter Stand (Version 1.0.0 / Build 2026120601)
- **Alle 14 Widgets** nach den freigegebenen Mockups gebaut (`render/W22.kt`, `W42.kt`, `W44.kt`), Hell und Dunkel
  gerendert und mit den Mockups verglichen. **Geprüft** im Emulator (Pixel-artig, API 36): Widget-Menü-Vorschau, Widget
  hinzufügen (Pin-Dialog), 2×2 Klassisch und 4×4 Monatsraster mit Live-Terminen, Monat vor/zurück (`NavReceiver`).
- **App** (`ui/MainActivity.kt`): Widgets-Galerie mit Live-Vorschau, Kalender wählen, Einstellungen (Design, Farbton,
  Deckkraft, Wochenstart, Countdown), Info und Update. **Geprüft** im Emulator.
- **Widget einrichten** (`widget/ConfigActivity.kt`): Layout innerhalb der Grösse, eigene Kalender, Design, Deckkraft,
  Countdown. Geprüft: Oberfläche öffnet sich mit Live-Vorschau; **Speichern und Ändern einzelner Werte nicht durchgeklickt**.
- **Update** (`update/Updates.kt`, nach Circle): Release-Prüfung läuft in der verkleinerten Release-APK
  (404 → «neuste Version»). **Nicht geprüft:** Laden und Installieren einer neueren APK (braucht ein öffentliches Release).
- Debug-Werkzeug `DevExportActivity` (nur Debug): Vorschaubilder, Icon, Beispieltermine.
- Release-Skripte `scripts/build-apk.sh`, `scripts/release.sh`; APK signiert und R8-verkleinert, im Emulator geprüft.

## Offene Punkte
- **Repo ist privat.** Solange es das ist, liefert die GitHub-API ohne Anmeldung 404, die Selbst-Update-Funktion
  findet nichts. Rolf muss das Repo auf «Public» stellen (oder entscheiden, wie sonst).
- Nicht auf einem echten Gerät und nicht auf anderen Launchern geprüft (Widget-Grössen werden aus den Optionen des
  Launchers gelesen; Samsung One UI, Nova usw. offen). Dynamisches Design nur auf API 31+ mit Systemfarben.
- Keine Unit-Tests geschrieben.
- Mehrere Widgets, Wochenstart Sonntag, Zeitzonenwechsel, Ganztagstermine über mehrere Tage: nur im Code bedacht, nicht geprüft.
- Auf dem Emulator (networkscan_phone) bleiben die Test-App und der lokale Kalender «demo» zurück.

## Nächste Schritte
1. Repo öffentlich stellen, dann ein Update testen: Release-APK mit kleinerem `versionCode` installieren und in der App
   «Nach Update suchen» → «Laden und installieren».
2. Auf einem echten Gerät ausprobieren (Pixel/Samsung), Widget-Grössen und Klickflächen der Knöpfe kontrollieren.
3. Wünsche von Rolf zu Layouts sammeln (weitere Varianten, Schriftgrössen, Termine anlegen aus dem Widget).

## Entscheidungen
- Widgets sind Canvas-Bitmaps statt Glance, damit sie exakt wie die Mockups aussehen. Preis: Text im Widget ist nicht
  auswählbar, Beschriftung für Screenreader steht als `contentDescription`.
- Vorlage ist Circle, nicht Travelbuddy (älter).
- «Abschlusspipeline» wurde als Commit, Push und GitHub-Release mit APK und `icon.png` verstanden (wie bei Circle).
