# HIG-Behebung Visual Inspector (Karte C7D4806B, 24.12.2026)

Aufnahmen aus IntelliJ IDEA 2026.2.3 auf dem virtuellen Bildschirm der CI mit der Testseite
`test-fixtures/php-site`; nur der Zweck „Bilder“ hat einen eigenen Treiber, der nicht ins Repo kommt.
Vorher: `main` d86c65d (Lauf 51668464483). Nachher: Commit der Korrekturen auf `brain/hig-fix-inspector` (Lauf 51671471979).

| Befund | Bild |
| --- | --- |
| B1 Adressfeld im schmalen Fenster | `b1-schmal.png`, `b1-schmal-dunkel.png` |
| H-1 Seite scrollt zum Rahmen | `h1-scrollen.png` |
| H-2 Rahmen bleiben am Element | `h2-rahmen.png` |
| H-3 Rahmen entfernen | `h3-entfernen.png` |
| H-4 Anleitung beim ersten Öffnen | `h4-start.png`, `h4-start-dunkel.png` |
| H-5 Adresse ohne `http://` | `h5-adresse.png` |
| H-6 Server erlauben (nur Vorschlag, nicht gebaut) | `h6-vorschlag.png` |
| H-7 Auswahl per Tastatur | `h7-tastatur.png` |

In der echten IDE hat Enter nach Alt+Pfeiltasten die Zeile 20 (`<h1>`) geöffnet.
Nicht geprüft: VoiceOver, sichtbare IDE auf macOS, WebStorm und PhpStorm von Hand.

## Nachbesserung nach der Abnahme (25.12.2026, PR 20)

Gleiche IDE und Testseite. `h4-start*`, `b1-schmal*` und `h6-vorschlag*` sind neu aufgenommen; neu sind
`adresse-abgewiesen.png`, `h3-escape.png` und `h7-nur-tasten.png`. H-6 bleibt ein Vorschlag, nicht gebaut.

Der Weg nur mit Tasten lief in der IDE: Find Action > „Open Local Server Page“, Adresse tippen, Enter, viermal Tab
in die Vorschau, Alt+Pfeile, Enter; der Cursor stand in Zeile 20. Nicht geprüft: macOS, VoiceOver.
