# Seite vom eingebauten Server: Lauf in einer IDE (2026-12-25, Karte 24EAB654)

IntelliJ IDEA 2026.2.3 auf einem virtuellen Bildschirm bei GitHub (kein Fenster auf einem Mac), Kopie von
`test-fixtures/demo-site`. Ein vorübergehender Treiber (Wegwerf-Zweig, nie zusammengeführt) hat mit echtem
Mausklick „Built-in server“ gedrückt, danach „Open in Inspector“ für `pages/about.html` und „Highlight in Preview“
ausgeführt, und das Plugin in IDEA zugelassen. Derselbe Lauf einmal mit dem Stand von `main` (vorher) und einmal
mit der Änderung (nachher).

| Bild | Hier prüfen |
| --- | --- |
| [1-button-light.png](1-button-light.png) | Knopf „Built-in server“: Startseite, „Inspector ready“, kein „Trust this origin“. |
| [2-file-dark.png](2-file-dark.png) | „Open in Inspector“: `about.html`, Rahmen um „About us“. |

Adresse, Statuszeile, Vertrauensknopf und Seitenzustand waren vorher und nachher gleich. Nicht geprüft:
WebStorm, PhpStorm und eine sichtbare IDE von Hand.
