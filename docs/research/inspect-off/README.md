# „Inspect: off“ bleibt aus: Lauf in einer IDE (2026-12-26, Karte 7582BB83)

IntelliJ IDEA 2026.2.3 auf virtuellem Bildschirm bei GitHub (kein Fenster auf einem Mac), Kopie von
`test-fixtures/demo-site` über den eingebauten Server. Ein vorübergehender Treiber auf einem Wegwerf-Zweig (nie
gemergt, Lauf 51985388832) hat mit echten Mausklicks bedient. „Vorher“ ist das Plugin von `main` (d661c31),
„Nachher“ dieser Stand.

| Dateien (`-light`, `-dark`) | Hier prüfen |
| --- | --- |
| [saved-light](saved-light.png), [saved-dark](saved-dark.png) | Aus, gespeichert: der Knopf sagt nachher weiter „Inspect: off“ |
| [link-light](link-light.png), [link-dark](link-dark.png) | Danach Klick auf „About“: nachher öffnet die Seite, vorher der Code |

Im selben Lauf (Protokoll, ohne Bild): Nachher bleibt es auch nach Seitenwechsel und „Go“ aus, ebenso nach
Alt+Klick und Speichern; wieder eingeschaltet, öffnet ein Klick nach dem Neuladen den Code (`index.html:23`).

Nicht geprüft: WebStorm und PhpStorm von Hand, eine PHP-Seite in der IDE (derselbe Ladeweg).
Die Wahl gilt, solange das Vorschaufenster lebt; nach einem Neustart der IDE ist Inspect wieder an.
