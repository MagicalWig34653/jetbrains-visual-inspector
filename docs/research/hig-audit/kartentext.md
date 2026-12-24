# Kartentext für 020EFA17 (vom Brain als Fortschritt einzutragen)

## Kurzfassung

- HIG-Prüfung 0.1.0 (`main` d86c65d) plus Entwurf „DOM-Baum“ (PR 17). Kein Produktcode geändert.
- Gebaute Oberfläche: 1 Blocker, 7 hoch, 11 mittel, 6 Nit. Entwurf: 5 Punkte.
- Zuerst ansehen: B1 (Adressfeld weg), H-1/H-2 (Rahmen am falschen Ort oder unsichtbar), H-4 (Start ohne Anleitung), H-5 (Adresse ohne `http://` abgewiesen), H-6 (Vertrauen kaum zu finden).
- Bericht mit Belegen: `docs/research/hig-audit/README.md`, Zweig `brain/hig-audit-visual-inspector`.
- Lehre: Jede Ansicht vor einem Release auch beim ersten Start und im schmalsten Fenster fotografieren.

## Befunde nach Schwere

„[Code]“ = aus dem Code abgeleitet, nicht am Bild gesehen.

### Blocker
- B1 · V1 Kopfzeile: im sehr schmalen Fenster verschwindet das Adressfeld ganz.

### Hoch
- H-1 · V4 Rahmen: Seite scrollt nicht zum gerahmten Element [Code].
- H-2 · V4 Rahmen: Rahmen bleiben nach Größenänderung oder Scrollen an alter Stelle [Code].
- H-3 · V4 Rahmen: Rahmen lassen sich nicht entfernen [Code].
- H-4 · V2 Erstes Öffnen: leere Vorschau ohne Anleitung [Code].
- H-5 · V10 Adressdialog: Adresse ohne `http://` wird per Dialog abgewiesen [Code].
- H-6 · V5 Vertrauen: Erklärung und Knopf nur in der Fußzeile, die Seite sieht normal aus.
- H-7 · V4 Vorschau: Elemente anklicken praktisch nur mit Maus [Code].

### Mittel
- M-1 · V3 Seite nicht geladen, V6 CSS-Regeln: zwei große leere Kästen.
- M-2 · V3, V8 Meldungsblasen: dieselbe Meldung zweimal, die zweite abgeschnitten.
- M-3 · V8 Meldungsblasen: Warnblase verdeckt Statuszeile und „Revoke trust“.
- M-4 · V4 Vorschau: Hinweisschild verdeckt Inhalt.
- M-5 · V4 Rahmen: Orange auf Weiß schwach (2,36:1), Unterschied zu Blau vor allem Farbe.
- M-6 · V7 Statuszeile, Meldungen: Fachsprache und Rohcodes [Code].
- M-7 · V8 Meldungen: bei PHP/Vue Rat zu einer Aktion, die dort fehlt [Code].
- M-8 · V1 Kopfzeile, V9 Menüs: „Built-in server“ und „Open Local Server Page“ sagen nicht, was sie tun; Adresse folgt Links nicht, kein Zurück [Code].
- M-9 · V6, V7, V11 Fremde IDE/kein JCEF: lange Texte abgeschnitten, ohne nächsten Schritt.
- M-10 · V9 Kontextmenü: Unpassendes verschwindet, Namen sehr lang [Code].
- M-11 · V2/V3 Vorschau beim Laden: keine sichtbare Anzeige [Code].

### Nit
- N-1 · V12 Plugin-Seite, Seitenleiste: kein eigenes Symbol.
- N-2 · V7 Statuszeile: klebt am linken Rand.
- N-3 · V1, V3: „Go“ im Fehlerzustand nicht hervorgehoben.
- N-4 · Belege `vue-adapter`, `php-css` (keine Ansicht): zeigen einen alten Stand.
- N-5 · V6 Eigenschaften: „Überschrieben“ für Screenreader vermutlich nur per Tooltip.
- N-6 · V4 Vorschau: gewähltes Element bleibt nicht markiert [Code].

### Entwurf DOM-Baum (V13, nicht gebaut)
- E-1 (hoch): Zustände fehlen (erster Start, nicht vertraut, unter 390 px, lange Adresse).
- E-2 (mittel): andere Knopfreihenfolge als gebaut.
- E-3 (mittel): Fachsprache und doppelte Meldung übernommen.
- E-4 (Nit): „Seite nicht erreichbar“ ohne Adresse und PHP-Befehl.
- E-5 (Nit): Schild verdeckt Überschrift, Vorschau ohne Rollhinweis abgeschnitten.

## Ungeprüft
- Erster Start ohne Seite (V2), „Trust this origin“ samt Dialog (V5), Ladezustand, Adress-Fehlerdialog (V10).
- Editor-Kontextmenü, Tools-Menü (V9), Blasen „PHP server command copied“ und „no source location“, „Next Instance“, Ergebnis von „Built-in server“.
- Fremde IDE und fehlendes JCEF (V11).
- Tastatur, VoiceOver, Überfahren in Bewegung, große IDE-Schrift, hoher Kontrast, Seiten-Zoom.
- Sichtbare IDE auf dem Mac am heutigen Stand, WebStorm von Hand, statisches HTML und Vue am heutigen Stand.

## Bilder an der Karte (ersetzen die vier unmarkierten)
| Datei | Bildunterschrift |
| --- | --- |
| 1-adressfeld-weg-sehr-schmal-markiert.png | Hier prüfen: Im sehr schmalen Fenster fehlt das Adressfeld. (B1) |
| 2-leere-listen-markiert.png | Hier prüfen: Seite nicht geladen, trotzdem zwei große leere Kästen. (M-1) |
| 3-meldung-doppelt-abgeschnitten-markiert.png | Hier prüfen: Dieselbe Meldung zweimal, unten abgeschnitten. (M-2) |
| 4-meldung-verdeckt-knopf-markiert.png | Hier prüfen: Die Warnung verdeckt Statuszeile und „Revoke trust“. (M-3) |
