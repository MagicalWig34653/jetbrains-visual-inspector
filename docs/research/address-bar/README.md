# Adresszeile: Lauf in einer IDE (2026-12-25, Karte B8360785)

IntelliJ IDEA 2026.2.3 auf virtuellem Bildschirm bei GitHub (kein Fenster auf einem Mac), Kopie von
`test-fixtures/demo-site`, ausgeliefert mit `python3 -m http.server 8765`. Ein vorübergehender Treiber auf einem
Wegwerf-Zweig (nie gemergt, Lauf 51815662850) hat `localhost:8765` getippt, Enter gedrückt und den Link „About“
mit der Maus geklickt. „Vorher“ ist das Vorschau-Paket von `main` (70c83c4), „Nachher“ dieser Stand.

| Dateien (`-light`, `-dark`) | Hier prüfen |
| --- | --- |
| `typed` | Nach dem Tippen ist die Seite da und das Feld zeigt die Adresse |
| `link` | Nach dem Klick nennt das Feld `…/pages/about.html`; vorher blieb die alte Adresse stehen |

Befund zur Breite: In der Standardbreite (456 px) hatte auch `main` schon eine eigene Zeile für das Feld, weil die
Knöpfe unter ca. 260 px Restbreite nach unten rutschen. Neu ist, dass das Feld bei jeder Breite eine eigene Zeile hat.

Nicht geprüft: WebStorm und PhpStorm von Hand, Seiten des eingebauten Servers in der IDE (nur Unit-Test),
vergrößerte IDE-Schrift.
