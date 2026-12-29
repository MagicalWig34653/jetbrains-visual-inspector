# Entscheidungen (Kurzform)

Vor neuer Arbeit lesen. Ausführlich: `docs/decisions/`. Neue Einträge: Datum, Entscheidung, Grund.

| Datum | Entscheidung | Grund |
| --- | --- | --- |
| 2026-11 | Nur Navigation, das Plugin ändert keinen Nutzercode (ADR 0008) | Produktauftrag |
| 2026-11-08 | Fremde localhost-Origins nur nach einmaliger Bestätigung (ADR 0010) | Jeder lokale Prozess kann dort lauschen |
| 2026-12-14 | Das Plugin liefert das PHP-Skript mit und kopiert den Startbefehl; PHP startet der Nutzer (ADR 0011) | Keine Prozesse, keine Dateien im Projekt |
| 2026-12-14 | PHP-Offsets kommen von der Platte, ungespeicherte Änderungen sind eine dokumentierte Grenze (ADR 0011) | Sonst neuer Kanal Server → IDE oder Schreiben von Dateien |
| 2026-12-14 | Skript schaltet opcache je Anfrage ab (ADR 0011) | Sonst hält opcache umgeschriebenen oder alten Code |
| 2026-12-14 | Adapter-Schnittstelle erst mit dem Vue-Adapter (ADR 0011) | Bei nur einem Adapter nichts zu abstrahieren |
| 2026-12-21 | Vue-Adapter liest die Dev-Angaben von Vue (`__vnode.ctx`, `__file`); kein Vite-Plugin im Nutzerprojekt (ADR 0012) | Nichts im Projekt des Nutzers ändern |
| 2026-12-21 | Vue wird auf Komponentenebene zugeordnet (Datei, Offset 0), nicht auf Template-Zeilen (ADR 0012) | Mehr gibt der Dev-Build nicht her; nie raten |
| 2026-12-21 | Adapter-Schnittstelle: `browser-extension/src/inspector/adapter.ts`; `data-vi-src` hat Vorrang | Eine gemeinsame Oberfläche, Adapter nur fürs Zuordnen |
| 2026-12-22 | Ein Klick öffnet weiter das Markup; die CSS-Regeln des Elements stehen als Liste unter der Vorschau (ADR 0013) | Ein Klick hat ein Ziel, CSS hat oft mehrere Regeln |
| 2026-12-22 | CSS erscheint beim Tippen in der Vorschau, PHP/HTML beim Speichern (ADR 0013) | PHP liest von der Platte; CSS kann ohne Datei ersetzt werden |
| 2026-12-22 | `plugin.xml` nennt `com.intellij.xml` als optionale Abhängigkeit, nicht den Alias `com.intellij.modules.xml` | Nur so ist der Verifier auf dem Mac und in PhpStorm 2026.2 grün |
| 2026-12-22 | Die Regelliste merkt sich jede Regel als mitwandernde Markierung im Dokument, statt die Seite neu zu befragen | Trifft die Regel auch nach Tippen, Speichern und geändertem Selektor |
| 2026-12-22 | CSS in `<style>`/`style` einer PHP-Seite bleibt „erst beim Speichern“ (dokumentiert, nicht live) | Teil der PHP-Datei, die PHP von der Platte liest (ADR 0013) |
| 2026-12-22 | Der Inspect-Knopf nennt seinen Zustand im Text („Inspect: on/off“) | Das IDE-Theme zeichnet den gedrückten Umschalter wie jeden Knopf |
| 2026-12-23 | Eigenschaften der gewählten Regel stehen als zweite Liste neben der Regelliste; die stärkste Regel ist gleich gewählt (ADR 0014) | Jede Regel und jede Eigenschaft bleibt mit einem Klick erreichbar |
| 2026-12-23 | „Überschrieben“ und berechnete Werte bestimmt die Seite, Namen und Zeilen liest die IDE aus der Datei (ADR 0014) | Nur der Browser kennt die Kaskade; Zeilen nie raten |

- 2026-12-24: Erstes Release ist 0.1.0, nur als Quellstand (kein Plugin-ZIP, kein Marketplace). Grund: frühe Entwicklung; der Auftrag f-8daa42ff verlangt nur ein GitHub-Release mit Notizen.
- 2026-12-24: Lädt die Seite nicht, zeigt die Vorschau an ihrer Stelle einen IDE-Leerzustand mit nächstem Schritt, keinen eigenen Knopf („Go“ lädt neu); Texte englisch wie die übrige Oberfläche. Grund: Die Fehlerseite des Browsers wird von unserer Navigationsregel blockiert; jede Funktion gibt es nur einmal.
- 2026-12-24: Die Seite meldet auf jedes Hervorheben die Zahl der sichtbar gerahmten Stellen; erst diese Antwort gilt als Erfolg. Grund: Senden allein beweist nichts.
- 2026-12-24: Die Meldung bei nicht geladener Seite ist umbrechender Text in normaler Textfarbe statt des grauen IDE-Leerzustands. Grund: Abnahme, 3,79:1 im dunklen Theme und kein Umbruch.
- 2026-12-24: Dieselbe Adresse lädt „Go“ über `cefBrowser.loadURL`. Grund: `JBCefBrowser.loadURL` ignoriert die zuletzt übergebene Adresse.
- 2026-12-24: GitHub-Releases sind erlaubt: Tag `v*` baut ZIP und `updatePlugins.xml`, Adresse `releases/latest/download/updatePlugins.xml` (kein eigener Server, keine Pages). Ersetzt „0.1.0 nur als Quellstand“; Marketplace bleibt gesperrt. Grund: Linos „Ja“ vom 24.12. (Karte 0F34CDF9).
- 2026-12-24: HIG-Behebung (Karte C7D4806B): In schmalem Fenster (unter ca. 260 px Platz fürs Adressfeld) rutschen die Knöpfe unter die Adresse. Grund: Sonst verschwindet das Feld.
- 2026-12-24: Hervorhebung aufheben per Escape in der Vorschau oder Kontextmenü-Aktion, kein eigener Knopf. Tastaturwahl mit Alt+Pfeilen und Enter nur bei „Inspect: on“. Grund: keine Umgestaltung.
- 2026-12-24: Vor der ersten Seite steht in der Vorschau ein Text mit den nächsten Schritten, ohne Knopf (wie beim Ladefehler). Adressfeld startet leer mit Beispiel als Platzhalter.
- 2026-12-24: H-6 (Vertrauen sichtbar oben statt unten rechts) ist nicht gebaut; Lino bekommt zuerst das Bild. Grund: deutlich sichtbare Änderung.
- 2026-12-25: Leiste „verwandte Dateien“ (Karte 7099F757): Reihenfolge Seite, Includes, Stylesheets, eigene Skripte; nur vorhandene Dateien im Projekt, ohne `vendor/` und `node_modules/`; die Leiste ist leer unsichtbar. Grund: nur eigene Dateien, nichts Geratenes.
- 2026-12-25: Das PHP-Skript hängt an Seiten mit markiertem HTML einen Kommentar mit den eingebundenen Dateien an. Grund: Includes ohne Markup (Einstellungen, Funktionen) sieht die Seite sonst nicht; JSON und andere Antworten bleiben unberührt.
- 2026-12-25: Media-Query-Leiste (Karte C80E1D60): Die Seite meldet nur ihre Stylesheets, die `@media`-Regeln liest die IDE aus den Projektdateien. Grund: Jede Regel hat so eine Zeile zum Öffnen, und die Balken folgen ungespeicherten Änderungen.
- 2026-12-25: Ist die gewählte Breite größer als das Werkzeugfenster, zoomt die Vorschau heraus, statt seitlich zu scrollen. Grund: Die Seite sieht wirklich 1280 px, das Fenster bleibt, wie es ist.
- 2026-12-25: Zweiter Weg zur Regel ist der Link „datei.css:Zeile“ neben dem Balken, kein Rechtsklick-Menü. Grund: sichtbar und mit der Tastatur erreichbar.
- 2026-12-25: Nur Breitengrenzen (`min-width`, `max-width`, `width <`), keine Höhen, kein `print`, keine verneinten Abfragen. Grund: Nur sie lassen sich über die Fensterbreite einstellen.
- 2026-12-25: Die Seite meldet zusätzlich die `@media`-Abfragen ihrer Stylesheets und die Namen der nicht lesbaren. Ergänzt „nur Stylesheets melden“: Ohne Projektdatei (CDN, Vite) gibt es Balken ohne Link („no project file“), die Projektdatei hat Vorrang. Grund: Abnahme, „keine Media Queries“ war falsch.
- 2026-12-25: „applies“ prüft die ganze Abfrage; passt nur die Breite und es gibt weitere Bedingungen, steht „width fits“. Grund: Abnahme.
- 2026-12-25: Beim Neuladen derselben Seite bleiben die Balken stehen, bei anderer Seite oder Ladefehler verschwinden sie. Grund: Abnahme, die Vorschau sprang.
- 2026-12-25: Den Kommentar mit den eingebundenen Dateien bekommen nur Ausgaben, die mit `<` beginnen (eigener Ausgabepuffer statt Shutdown-Funktion). Grund: JSON ohne `Content-Type` wurde sonst ungültig.
- 2026-12-25: Statuszeile (Karte 8CA78F4E): Jedes Ergebnis einer Seitenmeldung hat einen eigenen Satz (`PageOutcome`, `PageStatus.of`), ohne Codes oder Klassennamen des Plugins; das angeklickte Element heißt weiter wie auf der Seite (`h1`, `p.note`). Die Zeile bricht um, statt abgeschnitten zu werden. Bei „Inspect: off“ nennt „Ready“ zuerst den Schalter. Grund: „Error: not_found (Navigate)“ versteht niemand.
- 2026-12-28: Element ohne Quelle (Karte 8CA78F4E, Abnahme): „no source line is known for …“ statt „is not written in your files“, im Hinweis derselbe Wortlaut. Grund: Skripte, PHP-Strings und nicht instrumentierte Seiten erzeugen Elemente, die sehr wohl in den Dateien stehen.
- 2026-12-25: Komprimierte PHP-Seiten (Karte 7388E312): Der Puffer des Skripts entpackt gzip/deflate, hängt den Kommentar an und packt stückweise wieder ein; der Sonderweg im Shutdown entfällt. Grund: ein Weg für alle Fälle (selbst geschlossen, Puffer darüber, eigener Callback) statt nur dokumentierter Grenze. Brotli bleibt außen vor.
- 2026-12-25: Adresszeile (Karte B8360785): Das Feld hat immer eine eigene Zeile, die Knöpfe stehen darunter. Ersetzt „erst unter ca. 260 px rutschen die Knöpfe unter die Adresse“. Grund: In Standardbreite war der Dateiname nicht lesbar.
- 2026-12-25: Die Adresse folgt der Seite (Links, Weiterleitungen, History), nur für erlaubte lokale Adressen und nie über eine Eingabe, die gerade getippt wird. Seiten des eingebauten Servers stehen ohne Query. Grund: Sichtbar ist, was geladen ist, ohne die IDE-Tokens.
- 2026-12-25: CI lädt `release-files` nur noch bei rotem Lauf hoch, 3 Tage. Grund: GitHub-Actions-Speicher voll (Brain 9.12.); kein Job lädt die Dateien herunter.
- 2026-12-26: Speichern eines Skripts der Seite (Dateileiste) lädt die Vorschau neu, ohne Browser-Cache; Seiten mit `/@vite/client` bleiben unberührt. Grund: Die Vorschau zeigte still den alten Stand; ein Server mit `Last-Modified` hätte beim normalen Neuladen weiter das alte Skript geliefert; Vite tauscht seine Module selbst.
- 2026-12-26: Jede neue Seite übernimmt den Stand des Inspect-Knopfs (Knopf oder Alt+Klick), solange das Vorschaufenster lebt; nach einem IDE-Neustart ist Inspect wieder an. Grund: Karte 7582BB83 verlangt „gilt für die nächste Seite“, nicht über Neustarts hinaus.
- 2026-12-25: H-6 wird gebaut (Linos Ja, Frage 25765A61): Solange der Server nicht erlaubt ist, steht über der Seite der Hinweis „Clicks are off.“ mit dem Link „Trust host:port…“; unten bleibt nur „Revoke trust“. Ersetzt den Eintrag vom 24.12. zu H-6. Grund: Der Grund für wirkungslose Klicks stand nur ganz unten.
- 2026-12-29: Der Link „Trust host:port…“ im Hinweis ist ein `ActionLink` statt des Link-Labels der Hinweisleiste. Grund: Der alte Knopf war mit Tab erreichbar, das Link-Label wäre es nicht und zeigt keinen Fokus.
