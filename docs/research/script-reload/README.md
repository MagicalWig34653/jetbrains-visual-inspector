# Neuladen beim Speichern eines Skripts: Durchlauf in einer Test-IDE (2026-12-26, Karte 32EEBD3F)

IntelliJ IDEA 2026.2.3 (Ersatz für WebStorm) unter Xvfb auf GitHub, also ohne sichtbares Fenster. Erfundene Seite
`shop.html` mit `js/shop.js`; geändert wurde der Text im Editor, gespeichert mit Strg+S. „Vorher“ ist der Stand von
`main`, „Nachher“ dieser Zweig. Gesteuert von einem Wegwerf-Treiber, der nie zusammengeführt wird.

| Bild | Hier prüfen |
| --- | --- |
| `builtin-light.png` | Eingebauter Server: nach dem Speichern zeigt die Vorschau 30 statt 20 EUR |
| `own-server-light.png` | Eigener Server mit `Last-Modified` (`python3 -m http.server`, Dateien 30 Tage alt): 45 statt 30 EUR |

Serverprotokoll des eigenen Servers: nachher zweiter Abruf von `shop.html` und `js/shop.js`, vorher keiner.
Nicht geprüft: WebStorm selbst, macOS, eine laufende Vite-Seite (nur `PreviewSyncTest`).

Nebenfund (nicht geändert): Im dunklen IDE-Design bekommt eine Seite ohne eigene Hintergrundfarbe in der Vorschau
einen dunklen Hintergrund; ihr schwarzer Text ist dann kaum lesbar.
