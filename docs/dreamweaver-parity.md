# Funktionsabgleich mit Dreamweaver

Stand 2026-12-22. Adobe-Namen stehen nur in diesem Dokument, nie im Produkt.

**Quellenlage:** helpx.adobe.com lehnt automatische Abrufe ab (HTTP 403). Die Beschreibungen stammen aus der
Websuche über Adobes Hilfeseiten, nicht aus den gelesenen Seiten. „ungeprüft“ heißt: auch dort nicht
belegt, aus allgemeinem Wissen.

| Funktion in Dreamweaver | Stand im Plugin | Karte |
| --- | --- | --- |
| Live-Ansicht (Seite wie im Browser) | vorhanden (eingebaute Vorschau) | – |
| Vorschau folgt Änderungen | **neu:** CSS schon beim Tippen, PHP/HTML beim Speichern | – |
| Element anklicken → Stelle im Code | vorhanden (HTML, PHP, Vue) | – |
| Code Navigator: CSS-Regeln eines Elements, Sprung zur Zeile (ungeprüft) | **neu:** Liste unter der Vorschau | – |
| CSS-Designer, Selektoren zum Element („Current“) | **neu:** nur Lesen und Springen | – |
| CSS-Regel → betroffene Elemente | **neu:** „Highlight“ aus `.css` und `<style>` | – |
| CSS-Designer, Eigenschaften (gesetzt/berechnet) | **neu:** nur Lesen und Springen (ADR 0014) | 1 (erledigt) |
| Leiste „verwandte Dateien“ (Includes, Stylesheets, Skripte) | **neu:** Leiste über der Vorschau, Klick öffnet | 2 (erledigt) |
| Fensterbreiten und Media-Query-Leiste | vorhanden (nur Breiten, ohne Höhen) | 3 (erledigt) |
| Aus dem HTML/PHP-Code zu den CSS-Regeln des Tags (ungeprüft) | fehlt | 4 |
| DOM-Baum der Seite (DOM panel) | fehlt | 5 |
| Vorschau in externen Browsern und Geräten (ungeprüft) | fehlt (Backlog 18) | 6 |
| Bearbeiten in der Vorschau: Text, Klassen/IDs, Eigenschaften, Elemente einfügen und verschieben | fehlt, **widerspricht ADR 0008** | 7 |
| Code-Hilfen, Snippets, Emmet, Suchen/Ersetzen, Git | bringt die IDE mit | – |
| Test-Server einrichten | teilweise: Befehl wird kopiert, Start macht der Entwickler (ADR 0011) | – |

## Karten in Reihenfolge

Noch nicht auf dem Board angelegt: in diesem Lauf war Todolino nicht angemeldet. Texte zum Übernehmen:

1. **Eigenschaften der angeklickten Regel anzeigen.** Zur gewählten CSS-Regel stehen ihre Eigenschaften da,
   überschriebene durchgestrichen, dazu die berechneten Werte. Abnahme: `.name` in `shop.php` zeigt
   `font-weight: 600` mit Zeile; Klick springt dorthin.
2. **Verwandte Dateien.** Leiste über der Vorschau mit allen Dateien der Seite (Includes, Stylesheets,
   eigene Skripte); Klick öffnet. Abnahme: `shop.php` zeigt `menu.php`, `shop.css`, `base.css`.
3. **Fensterbreiten.** Vorgaben (Handy, Tablet, Desktop) und je `@media`-Grenze ein Balken; Klick stellt
   die Breite ein, ein zweiter Weg öffnet die Regel. Abnahme: bei 390 px greift die Handy-Regel sichtbar.
4. **Vom Code zu den Regeln.** Cursor in einem Tag: dieselbe Regelliste wie beim Klick in der Vorschau.
5. **Seitenstruktur.** Baum der Elemente, Auswahl in beide Richtungen.
6. **Externe Browser.** Chrome/Firefox-Erweiterung mit angemeldetem lokalem Kanal (Backlog 18).
7. **Bearbeiten in der Vorschau.** Erst nach Entscheidung: das Plugin ändert bisher nie Nutzercode
   (ADR 0008). Mögliche erste Stufe: CSS-Werte in der Liste ändern, als normale, rückgängig machbare
   Änderung im Editor.

## Quellen (über Websuche)

- <https://helpx.adobe.com/dreamweaver/using/cef-integration.html> (Bearbeiten in der Live-Ansicht)
- <https://helpx.adobe.com/dreamweaver/using/dom-panel.html>
- <https://helpx.adobe.com/hu/dreamweaver/using/css-designer.html>
- <https://helpx.adobe.com/dreamweaver/extend/related-files.html>
- <https://helpx.adobe.com/hu/dreamweaver/using/visual-media-queries.html>
