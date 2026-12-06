# CalWidget

Android-App mit 14 Kalender-Widgets (2×2, 4×2, 4×4). Pakete `ch.rolfwalker.calwidget`, minSdk 29, Kotlin, Compose.
Vorlage für Aufbau und Update-Mechanismus ist Circle (`../Circle/android`), nicht Travelbuddy. Mockups: `mockups/index.html`.

- Build: `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew assembleDebug`. Code-Kommentare und Commit-Messages Englisch.
- Widgets sind **Canvas-Bitmaps** (`render/`), keine Glance-/RemoteViews-Elemente: `Renderer.render` zeichnet pro Variante
  (`W22.kt`, `W42.kt`, `W44.kt`) in dp-Koordinaten, `widget/WidgetUpdater.kt` setzt das Bild in ein `RemoteViews`.
  Klickflächen für die gezeichneten Knöpfe sind transparente Overlays in `res/layout/widget_*.xml` (feste Position,
  muss zu `Parts.kt` / `W42.kt` passen: `BTN`, `MINI_*`).
- 14 Provider `widget/Providers.kt` + je ein XML `res/xml/widget_<id>.xml` + Eintrag im Manifest. Neue Variante:
  `Variants.kt`, `draw…`, `Renderer.render`, Provider-Klasse, XML, Manifest, Strings, Vorschaubild.
- Vorschaubilder fürs Widget-Menü (`res/drawable-nodpi/preview_*.png`) und `scripts/icon-source.png` erzeugt der
  Debug-Build: `adb shell am start -n ch.rolfwalker.calwidget/.dev.DevExportActivity --es mode export`, Dateien unter
  `files/export/` (per `run-as` holen). `--es mode seed` schreibt Beispieltermine in einen lokalen Kalender «demo»,
  `--es mode unseed` löscht ihn. Debug-Build braucht `pm grant … READ_CALENDAR / WRITE_CALENDAR`.
- Release: `sh scripts/release.sh` (baut die signierte, verkleinerte APK nach `apk/CalWidget-<V>-<Code>.apk`,
  legt `icon.png` dazu, `gh release create … --latest`). Vorher `versionCode` (yyyymmddNN) erhöhen, committen, pushen.
  Schlüssel `calwidget-release.jks` und `keystore.properties` nur lokal, nie committen (Rolf sichert sie).
- Die App aktualisiert sich aus dem **neusten** GitHub-Release (`update/Updates.kt`): APK-Name beibehalten, das Repo
  muss **öffentlich** sein, sonst liefert die API 404 und die App meldet «neuste Version».
- Vor jedem Release die **verkleinerte** Release-APK im Emulator prüfen (R8, kotlinx.serialization-Regeln in
  `app/proguard-rules.pro`).
