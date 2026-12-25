# Fensterbreiten und Media-Query-Leiste (2026-12-25, PR #21 und #22)

Echter Lauf in PhpStorm 2026.3.2 (isolierte Test-IDE, Fenster außerhalb des Bildschirms, lokal gebautes Plugin)
mit erfundenen Seiten: `test-fixtures/responsive-site/` und drei Testseiten außerhalb des Repos (sieben
Grenzen, fremdes Stylesheet, keine Media Queries). Ein Hilfsplugin außerhalb des Repos hat die Knöpfe gedrückt.

| Bild | Hier prüfen |
| --- | --- |
| [phone-390-light.png](phone-390-light.png) | „Phone 390“: die Handy-Regel greift (eine Spalte, rote Kopfzeile), Balken „up to 480 px · applies“. |
| [tablet-768-light.png](tablet-768-light.png) | „Tablet 768“: zwei Spalten, nur „up to 900 px“ gilt. |
| [range-rule-768-light.png](range-rule-768-light.png) | Regel „600 bis 899 px“ bei 768: beide Grenzen „applies“. Sieben Grenzen, die Liste scrollt. |
| [range-rule-1280-dark.png](range-rule-1280-dark.png) | Dieselbe Regel bei „Desktop 1280“: „from 600 px“ ohne „applies“, nur „from 1100 px“ gilt. |
| [hover-light.png](hover-light.png) | Maus über „up to 900 px“: Fläche und Rahmen zeigen, dass der Balken ein Knopf ist. |
| [more-places-menu-dark.png](more-places-menu-dark.png) | „many.css:6 +1“ geklickt: Menü mit beiden Zeilen. |
| [unreadable-stylesheet-light.png](unreadable-stylesheet-light.png) | Fremdes Stylesheet wird beim Namen genannt; die Regel eines vom Script erzeugten Stils hat „no project file“. |
| [unreadable-stylesheet-dark.png](unreadable-stylesheet-dark.png) | Dasselbe dunkel. |
| [no-media-rules-light.png](no-media-rules-light.png) | Seite ohne Media Queries: der Hinweis steht nur, wenn alles gelesen wurde. |
| [rule-opened-light.png](rule-opened-light.png) | Link „site.css:20“ hat die Regel im Editor geöffnet (Cursor in Zeile 20). |

Das Menü ist ein eigenes Fenster der IDE; das Hilfsplugin zeichnet es an seiner Stelle unter dem Link ins Bild,
mit einem einfachen Rahmen statt des Schattens.

Neu laden: die Höhe der Leiste wurde während des Ladens wiederholt gemessen, hell und dunkel durchgehend
125 px wie davor. Gemessen in der Seite (`innerWidth`, hell und dunkel gleich): Tablet 768, Phone 390,
Desktop 1280.

Nicht geprüft: WebStorm, eine sichtbare IDE mit Maus und Tastatur, VoiceOver, 200 % Schriftgröße, eine
PHP-Seite in der IDE (die Zuordnung dafür deckt nur der Unit-Test ab), ein echter Vite-Dev-Server.
