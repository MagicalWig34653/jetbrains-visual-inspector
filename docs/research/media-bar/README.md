# Fensterbreiten und Media-Query-Leiste (2026-12-25)

Echter Lauf in PhpStorm 2026.3.2 (isolierte Test-IDE, Fenster unsichtbar, lokal gebautes Plugin) mit der
erfundenen Seite `test-fixtures/responsive-site/`. Ein Hilfsplugin außerhalb des Repos hat die Knöpfe gedrückt.

| Bild | Hier prüfen |
| --- | --- |
| [phone-390-light.png](phone-390-light.png) | „Phone 390“: die Handy-Regel greift (eine Spalte, rote Kopfzeile), Balken „up to 480 px · applies“. |
| [desktop-1280-dark.png](desktop-1280-dark.png) | „Desktop 1280“ in schmalerem Fenster: verkleinert dargestellt, die Seite sieht trotzdem 1280 px (drei Spalten). |
| [narrow-window-phone-light.png](narrow-window-phone-light.png) | Sehr schmales Werkzeugfenster (340 px): „Phone 390“ gilt weiter, die Knöpfe brechen um. |
| [rule-opened-light.png](rule-opened-light.png) | Link „site.css:20“ neben dem Balken hat die Regel im Editor geöffnet (Cursor in Zeile 20). |

Gemessen in der Seite (`innerWidth`, hell und dunkel gleich): volle Breite 720, Phone 390, Desktop 1280,
Balken 900 und 480 je ihre Breite, schmales Fenster 390. Eine getippte, ungespeicherte Regel
`@media (max-width: 600px)` erschien als neuer Balken; eine Seite ohne Media Queries zeigt den Hinweis.

Nicht geprüft: WebStorm, eine sichtbare IDE mit Maus und Tastatur, VoiceOver, eine PHP-Seite in der IDE
(die Zuordnung dafür deckt nur der Unit-Test ab).
