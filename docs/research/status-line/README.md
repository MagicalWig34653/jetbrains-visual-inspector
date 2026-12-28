# Statuszeile in Klartext: Lauf in einer IDE (2026-12-25)

IntelliJ IDEA 2026.2.3 auf einem virtuellen Bildschirm bei GitHub (kein Fenster auf einem Mac), eine Kopie von
`test-fixtures/php-site` mit einer Beispielseite `demo.php`, PHP-Server mit dem mitgelieferten Skript, echte
Mausklicks in die Vorschau. Ein Testtreiber auf einem Wegwerf-Zweig (nie in `main`) lässt das Plugin auch in IDEA
laufen; sonst ist der Plugin-Code der dieses Stands.

| Bild | Hier prüfen: die Zeile unten rechts unter „Visual Inspector“ |
| --- | --- |
| `before-no-source-light` | Vorher (`main`): „Unmappable: <p> has no source location“ |
| `3-no-source-light` | Klick auf den Absatz aus dem Skript, Stand 05f5a0f: „Nothing opened: no source line is known for p.row. A script or PHP code may have built it.“ |
| `no-source-before-after` | Vorher/nachher mit Markierung, auch für den Absatz aus einem PHP-String (Lauf am 2026-12-28) |
| `1-loaded-light` | Seite geladen: „Ready. Click an element on the page to open its code.“ |
| `2-opened-light` | Klick auf die Überschrift: „Opened demo.php (h1.row)“ |
| `4-missing-file-dark` | Datei nach dem Laden gelöscht: was nicht ging und der nächste Schritt |
| `5-narrow-light` | Schmales Fenster: der Satz bricht um und bleibt vollständig |
| `6-inspect-off-light` | „Inspect: off“, Seite neu geladen: die Zeile nennt zuerst den Schalter |

Lauf zu `6-inspect-off-light` am 2026-12-28 auf dem mit PR 29 bis 31 zusammengeführten Stand (8efbaa6); dort
liefen die Klickfälle noch einmal mit gleichem Ergebnis.

Nicht geprüft: WebStorm und PhpStorm von Hand, vergrößerte IDE-Schrift, VoiceOver.
