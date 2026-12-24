# HIG-Prüfung Visual Inspector (f-63dd8176, Karte 020EFA17)

Stand: 24.12.2026. Prüfer: Prüf-Session, hat die Oberfläche nicht gebaut. Kein Produktcode geändert.
Geprüft: `main` d86c65d (Version 0.1.0); dazu der Entwurf „DOM-Baum“ (PR 17, `brain/dom-tree-f5bc2797` 3d97912, nicht gebaut).

Bilder: CI-Artefakt `shots` Lauf 51539114840 (Zweig `tmp/ide-shots-f-a394e03c`, 64db2023, IntelliJ IDEA 2026.2.3 auf virtuellem Bildschirm, hell und dunkel; Ausschnitte in diesem Ordner) und `docs/research/*` (PhpStorm/WebStorm, teils ältere Stände). Die CI-Bilder stammen von einem Stand vor dem Release; ein Build genau von d86c65d wurde nicht fotografiert.

Beleg-Art je Befund: **[Bild]** am Bild gesehen, **[Code]** aus dem Code abgeleitet und nicht am Bild gesehen, **[Vermutung]** offen.

## Ergebnis in Kürze

1 Blocker, 7 hoch, 11 mittel, 6 Nit (gebaute Oberfläche), dazu 5 Punkte zum Entwurf.
Gut: hell und dunkel in den angesehenen Bildern lesbar; die Meldung „Seite nicht geladen“ erklärt den nächsten Schritt; „Überschrieben“ ist auch ohne Farbe erkennbar; Erfolg wird erst nach Antwort der Seite gemeldet.

## Befunde nach Schwere

### Blocker

**B1 · Kopfzeile: In sehr schmalem Fenster verschwindet das Adressfeld ganz.** [Bild] `1-adressfeld-weg-sehr-schmal-markiert.png` (dunkel; hell ebenso aufgenommen). Bei rund 320 px bleiben nur „Inspect: on“, „Go“, „Built-in server“; die Meldung sagt „press Go“, die Adresse ist weder sichtbar noch änderbar. Schon in Standardbreite ist sie abgeschnitten (`../rule-properties/3-narrow-light.png`). H2, H48. Nur bei schmalem Fenster; in `docs/current-state.md` schon als offen notiert.

### Hoch

**H-1 · Hervorheben: Die Seite scrollt nicht zum gerahmten Element.** [Code] `browser-extension/src/inspector/inspector.ts:165` scrollt nur bei „Next Instance“; `highlightSelector` nie. Die Statuszeile meldet „Highlighted … in 1 place“, auch wenn die Stelle außerhalb des sichtbaren Teils liegt. H50, H1.

**H-2 · Hervorheben: Rahmen bleiben an alter Stelle stehen.** [Code] Kein Zuhören auf Größenänderung oder Scrollen (`inspector.ts`; nur `load` und Live-CSS setzen Rahmen neu). Wird das Werkzeugfenster breiter/schmaler oder scrollt ein innerer Bereich, rahmt das Orange etwas anderes. H2, H50.

**H-3 · Hervorheben: Rahmen lassen sich nicht entfernen.** [Code] Die Nachricht `clear` ist definiert (`BridgeMessage.kt:236`), die IDE sendet sie nirgends; es gibt keine Aktion zum Aufheben. Nur neues Hervorheben oder Neuladen. H44.

**H-4 · Start: Leere Vorschau ohne Anleitung.** [Code] `PreviewPanel.kt:68,78`: beim ersten Öffnen leere Seite (`about:blank`), nur unten „Waiting for a preview page“. Kein Satz, was zu tun ist, kein Knopf für die offene Datei. Das Adressfeld ist mit `http://localhost:63342/` vorbelegt, ohne Erklärung. H45.

**H-5 · Adresse ohne `http://` wird abgewiesen, per Dialog.** [Code] `PreviewUrlPolicy.kt` verlangt das Schema; `localhost:8000/shop.php` öffnet „Only http://localhost and http://127.0.0.1 URLs can be previewed.“ (`PreviewPanel.kt:296`), obwohl der Rechnername stimmt. Kein Hinweis am Feld, keine Ergänzung. H39, H42, H43, H49.

**H-6 · Nicht vertraute Seite: Der entscheidende Knopf steht unten rechts, die Seite sieht normal aus.** [Code] + [Bild] Ohne „Trust this origin“ tut ein Klick nichts; Erklärung und Knopf stehen nur in der einzeiligen Fußzeile (`PreviewPanel.kt:241,274`), die bei Schmalheit abschneidet und von Meldungen verdeckt wird (`4-meldung-verdeckt-knopf-markiert.png`). „Origin“ wird nicht erklärt. Der Zustand selbst ist nicht fotografiert. H7, H1, H53.

**H-7 · Klicken in der Vorschau praktisch nur mit Maus.** [Code] Überfahren und Klicken wählen das Element; eine Tastaturbedienung zum Durchgehen der Elemente gibt es nicht (nur fokussierbare Links/Felder lösen mit Enter einen Klick aus). Die Gegenrichtung (Editor → Vorschau, Regelliste mit Enter) geht per Tastatur. VoiceOver nicht geprüft. H25.

### Mittel

**M-1 · Zwei große leere Kästen unter der Vorschau.** [Bild] `2-leere-listen-markiert.png`: Regel- und Eigenschaftenliste stehen ohne Inhalt da und nehmen rund ein Drittel der Höhe, auch wenn die Seite gar nicht geladen ist. Darüber steht weiter „Click an element in the preview …“. H1, H45.

**M-2 · Dieselbe Meldung zweimal, die zweite abgeschnitten.** [Bild] `3-meldung-doppelt-abgeschnitten-markiert.png`: Der Text der Vorschau erscheint wortgleich als Warnblase und endet dort mit „… for Visual...“. H48, H52.

**M-3 · Warnblase verdeckt Statuszeile und „Revoke trust“.** [Bild] `4-meldung-verdeckt-knopf-markiert.png`. H3.

**M-4 · Hinweisschild in der Vorschau verdeckt Inhalt.** [Bild] `../rule-properties/2-overridden-dark.png`: `span.name shop.php` liegt über der Zeile „Coffee“ und bleibt nach dem Klick stehen. [Code] Am oberen Seitenrand liegt es auf dem Element selbst, am rechten Rand läuft es hinaus. H3, H48.

**M-5 · Orange Rahmen auf weißen Seiten schwach.** Aus Farbwerten berechnet: `#ff8a1f` auf Weiß 2,36:1 (für Markierungen sind 3:1 üblich); Blau 3,73:1; auf `#1e1f22` 6,99 bzw. 4,42:1. Überfahren und Hervorheben unterscheiden sich vor allem durch die Farbe. H12, H14.

**M-6 · Fachsprache und Rohcodes in Statuszeile und Meldungen.** [Code] `PreviewPanel.kt:168-186,241`: „Error: <code> (Navigate)“, „Dropped a message (<code>)“, „Received …“, „Unmappable: <em> has no source location“, „Blocked a message from an origin …“; dazu „generated at runtime“ und „npm run build:inspector …“. H49, H53.

**M-7 · Falscher Rat beim Hervorheben aus PHP/Vue.** [Code] `HighlightTarget.kt:44` rät zu „Open Current HTML File in Visual Inspector“; diese Aktion ist bei `.php`/`.vue` ausgeblendet (`InspectorActions.kt`, `isHtml`). H49.

**M-8 · Knöpfe und Aktionen sagen nicht, was sie tun.** [Code] „Built-in server“ ist kein Verb; „Open Local Server Page“ öffnet nichts, sondern setzt nur den Cursor ins Adressfeld. Nach Klicks auf Links in der Vorschau bleibt die alte Adresse stehen, „Go“ springt dorthin zurück; „Zurück“ gibt es nicht (`PreviewPanel.kt:270-273,446`; Adresse nur in Zeilen 326/355 gesetzt). H24, H30, H50.

**M-9 · Lange Texte werden abgeschnitten.** [Bild] Kopf der Regelliste „… to see its CSS…“, Statuszeile hinter der Warnblase. [Code] Statuszeile und die Sätze „Visual Inspector only works in …“ / „The embedded browser (JCEF) …“ sind einzeilig ohne Umbruch und ohne nächsten Schritt (`InspectorToolWindowFactory.kt`). H34, H48, H49.

**M-10 · Kontextmenü: Nicht Passendes verschwindet, Namen sehr lang.** [Code] Aktionen werden ausgeblendet statt ausgegraut; im Untermenü „Visual Inspector“ wiederholen die Einträge „Visual Inspector“. H33, H52.

**M-11 · Laden ohne sichtbare Anzeige in der Vorschau.** [Code] Nur „Loading the page…“ unten; die Vorschau bleibt leer oder alt. H46.

### Nit

- **N-1** Kein eigenes Symbol: graues Stecker-Symbol in der Plugin-Liste, Platzhalterzeichen in der Seitenleiste. [Bild] `../release/1-offered-light.png`; kein `pluginIcon.svg`, kein `icon` in `plugin.xml`. H19.
- **N-2** Statuszeile klebt ohne Innenabstand am linken Rand, die Listenköpfe haben Abstand. [Bild] `2-leere-listen-markiert.png`. H1.
- **N-3** Im Fehlerzustand ist „Go“ (nächster Schritt) nicht hervorgehoben; der PHP-Befehl ist nur als Menüpfad genannt. Ein eigener Knopf wurde am 24.12. bewusst verworfen (`docs/entscheidungen.md`). H23, H45.
- **N-4** `../vue-adapter/*` und `../php-css/*` zeigen den alten Stand („Inspect“ ohne Zustand, „Highlight sent“). Als Beleg für heute nicht brauchbar.
- **N-5** „Überschrieben“ erreicht Screenreader vermutlich nur über den Tooltip. [Vermutung] H25.
- **N-6** Nach dem Klick bleibt das gewählte Element in der Seite nicht markiert, sobald die Maus weg ist. [Code] H34.

### Entwurf „DOM-Baum“ (PR 17, nicht gebaut)

Bilder im Zweig `brain/dom-tree-f5bc2797`, `docs/research/dom-tree/`.

- **E-1 · Hoch:** Zustände fehlen im Entwurf: erster Start ohne Seite, Seite nicht vertraut, Fenster schmaler als 390 px, sehr lange Adresse.
- **E-2 · Mittel:** Kopfzeile „Go, Built-in server, Inspect“, gebaut ist „Inspect, Go, Built-in server“. H26, H52.
- **E-3 · Mittel:** „Unmappable: <em> has no source location“ und die doppelte Meldung (Blase plus Statuszeile) sind übernommen. H53.
- **E-4 · Nit:** „Seite nicht erreichbar“ nennt weder Adresse noch PHP-Befehl, anders als heute. H49.
- **E-5 · Nit:** Schild mit vollem Projektpfad verdeckt die Überschrift; Vorschau bricht mitten in „Level heading“ ab, ohne Rollhinweis. H8.
- Ohne Befund: hell/dunkel lesbar (Nebentext 6,15:1 hell, 6,17:1 dunkel, berechnet), Ladegerüst vorhanden, Baum und Styles rollen getrennt, nicht verschachtelt.

## Je Seite

„Bild“ heißt: ein Bild wurde angesehen. Von den CI-Bildern wurde eine Auswahl geöffnet.

| Ansicht | hell | dunkel | leer | ladend | voll | Fehler | Befunde |
| --- | --- | --- | --- | --- | --- | --- | --- |
| V1 Kopfzeile | Bild | Bild | ungeprüft | ungeprüft | Bild | Bild | B1, M-8, N-3 |
| V2 Vorschau beim ersten Öffnen | ungeprüft | ungeprüft | nur Code | ungeprüft | – | – | H-4 |
| V3 „Page did not load“ | Bild | Bild | – | ungeprüft | – | Bild | M-1, M-2, N-3 |
| V4 Überfahren und Rahmen | Bild | Bild | Bild (nichts gefunden) | ungeprüft | Bild | Bild | H-1, H-2, H-3, H-7, M-4, M-5, N-6 |
| V5 Vertrauen (Knopf, Fußzeile, Dialog) | Bild („Revoke“) | Bild („Revoke“) | ungeprüft | – | – | ungeprüft | H-6 |
| V6 CSS-Regeln und Eigenschaften | Bild | Bild | Bild | ungeprüft | Bild (3 Regeln) | ungeprüft | M-1, M-9, N-5 |
| V7 Statuszeile | Bild | Bild | Bild | ungeprüft | Bild | Bild | M-6, M-9, N-2 |
| V8 Meldungsblasen | Bild | Bild | – | – | – | Bild | M-2, M-3, M-7 |
| V9 Editor- und Tools-Menü, Kürzel | ungeprüft | ungeprüft | – | – | – | – | M-8, M-10 |
| V10 Dialoge (Adresse, Vertrauen) | ungeprüft | ungeprüft | – | – | – | nur Code | H-5 |
| V11 Fremde IDE / kein JCEF | ungeprüft | ungeprüft | – | – | – | nur Code | M-9 |
| V12 Plugin-Seite, Symbole | Bild | ungeprüft | – | – | Bild | ungeprüft | N-1 |
| V13 Entwurf DOM-Baum | Bild | Bild | Bild | Bild | Bild | Bild | E-1 bis E-5 |

Größen: Desktop-Plugin, darum statt 390/820/1280 px die Breite des Werkzeugfensters. Handy und Tablet: N/A.

## Ungeprüft

- Erster Start ohne Seite (V2), „Trust this origin“ samt Dialog (V5), Ladezustand, Adress-Fehlerdialog (V10).
- Editor-Kontextmenü, Tools-Menü, Blasen „PHP server command copied“ und „no source location“, „Next Instance“, Ergebnis von „Built-in server“.
- Fremde IDE und fehlendes JCEF (V11).
- Tastatur, VoiceOver, Überfahren in Bewegung, vergrößerte IDE-Schrift, Theme mit hohem Kontrast, Zoom der Seite.
- Sichtbare IDE auf dem Mac am heutigen Stand, WebStorm von Hand, statische HTML-Seite und Vue am heutigen Stand.

## HIG-Prüfung

Liste: `orchestrator/.claude/skills/abnahme/references/hig.md`. Links: `https://developer.apple.com/design/human-interface-guidelines/` + Pfad.

| Nr | Stand | Beleg / Grund | Link (Pfad) |
| --- | --- | --- | --- |
| H1 | Verstoß | M-1, H-1, H-6, N-2 | layout#Visual-hierarchy |
| H2 | Verstoß | B1, H-2 | layout#Adaptability |
| H3 | Verstoß | M-3, M-4 | layout#Guides-and-safe-areas |
| H4 | N/A | kein Handy (IDE-Plugin) | designing-for-ios#Best-practices |
| H5 | N/A | kein Tablet | designing-for-ipados#Best-practices |
| H6 | erfüllt | Fenster frei skalierbar, Kürzel für Hervorheben und nächste Stelle; Breitenmängel unter H2 | designing-for-macos#Best-practices |
| H7 | Verstoß | H-6 | layout#macOS |
| H8 | erfüllt (gebaut), Verstoß (Entwurf) | IDE-Rollbalken, keine verschachtelten gleichgerichteten Flächen; E-5 | scroll-views#Best-practices |
| H9 | erfüllt (angesehene Ansichten) | Bildpaare hell/dunkel | dark-mode#Best-practices |
| H10 | erfüllt | folgt dem IDE-Theme, kein eigener Schalter | dark-mode#Best-practices |
| H11 | erfüllt | IDE-Komponenten; Rahmenfarben fest, siehe H12. Die weiße Webseite ist Inhalt der Seite | dark-mode#Dark-Mode-colors |
| H12 | Verstoß | M-5; Meldungstext 18,7:1 hell, 10,3:1 dunkel laut `../honest-messages/README.md` | accessibility#Vision |
| H13 | erfüllt | Blau = Überfahren, Orange = Hervorheben | color#Best-practices |
| H14 | Verstoß | M-5 | color#Inclusive-color |
| H15 | N/A | keine Milchglasflächen | materials#Liquid-Glass |
| H16 | erfüllt | IDE-Schrift 13 pt, Schild 12 px | typography#Ensuring-legibility |
| H17 | erfüllt | fett für Titel und Selektor, sonst eine Familie | typography#Conveying-hierarchy |
| H18 | nicht prüfbar | kein Bild mit großer Schrift | typography#Supporting-Dynamic-Type |
| H19 | Verstoß | N-1 | icons#Best-practices |
| H20 | erfüllt | keine eigenen Bilder | images#Best-practices |
| H21 | erfüllt | Knöpfe rund 28 px hoch, Listenzeilen rund 22 px (mindestens 20) | accessibility#Mobility |
| H22 | erfüllt | Standard-Knöpfe der IDE; Zustand von „Inspect“ steht als Text (Entscheidung 22.12.) | buttons#Best-practices |
| H23 | Verstoß | N-3 | buttons#Role |
| H24 | Verstoß | M-8 | buttons#Content |
| H25 | Verstoß | H-7, N-5 | accessibility#Speech |
| H26 | nicht prüfbar (gebaut), Verstoß (Entwurf) | Fokus nicht fotografiert, Kürzel nicht auf Kollisionen getestet; E-2 | keyboards#Best-practices |
| H27 | erfüllt | Dateiname nur beim Überfahren, Klick führt trotzdem hin | pointing-devices#Touch-support-for-hidden-controls |
| H28 | erfüllt | „Inspect: on/off“ benennt den Zustand | toggles#Best-practices |
| H29 | N/A | keine Segmentleiste | segmented-controls#Best-practices |
| H30 | Verstoß | M-8 | toolbars#Best-practices |
| H31 | N/A | keine Reiter | tab-bars#Best-practices |
| H32 | N/A | keine Seitenleiste | sidebars#Best-practices |
| H33 | Verstoß | M-10 | menus#Labels |
| H34 | Verstoß | M-9, N-6 | lists-and-tables#Best-practices |
| H35 | N/A | keine Suche | search-fields#Best-practices |
| H36 | N/A | keine Diagramme | charts#Best-practices |
| H37 | erfüllt (Code) | Dialoge kurz, mit Abbrechen; keine Eingaben gehen verloren | modality#Best-practices |
| H38 | N/A | keine Blätter | sheets#Best-practices |
| H39 | Verstoß | H-5 | alerts#Buttons |
| H40 | N/A | keine Aktionsauswahl | action-sheets#Best-practices |
| H41 | N/A | keine Popover | popovers#Best-practices |
| H42 | Verstoß | H-5 | entering-data#Best-practices |
| H43 | Verstoß | H-5; Adressfeld ohne Beschriftung oder Platzhalter | text-fields#Best-practices |
| H44 | Verstoß | H-3 | undo-and-redo#Best-practices |
| H45 | Verstoß | H-4, M-1, N-3 | writing#Best-practices |
| H46 | Verstoß | M-11 (nur Code) | loading#Best-practices |
| H47 | N/A | keine langen Vorgänge | progress-indicators#Best-practices |
| H48 | Verstoß | B1, M-2, M-4, M-9 | typography#Supporting-Dynamic-Type |
| H49 | Verstoß | H-5, M-6, M-7, M-9, E-4 | writing#Best-practices |
| H50 | Verstoß | H-1, H-2, M-8 | feedback#Best-practices |
| H51 | N/A | keine eigene Bewegung | motion#Best-practices |
| H52 | Verstoß | M-2, M-10, E-2 | writing#Best-practices |
| H53 | Verstoß | H-6, M-6, M-8 | inclusion#Welcoming-language |
| H54 | erfüllt (Code) | kein Startbild; die Adresse wird nicht gemerkt, siehe H-4 | launching#Best-practices |
| H55 | erfüllt | keine Einführung; der Hinweis beim Start fehlt, siehe H-4 | onboarding#Best-practices |
| H56 | N/A | kein Konto | managing-accounts#Deleting-accounts |
| H57 | erfüllt | keine Einstellungen | settings#Best-practices |
| H58 | erfüllt (Code) | Vertrauen erst bei Bedarf, mit Grund im Dialog | privacy#Requesting-permission |

## Gegenprobe Linos Kritiken

- K1/K2 (undurchsichtig, Standardweg fehlt): teilweise bei H-4 und H-6.
- K3 (Mensch und Agent): N/A, das Plugin hat keine Agentenschnittstelle.
- K4 (mehrere Stellen, unübersichtlich): M-2. Sonst wenige Bedienelemente (4 in der Kopfzeile, 1 unten).
- K5 (Besitzer aussperren): nein, Vertrauen ist jederzeit erteilbar.
- K6/K9 (wirkt unfertig): M-1, N-1.
- K7 (Konzept mit PDF): beim DOM-Baum liegen Bilder vor; ob ein PDF an dessen Karte hängt, nicht geprüft.
- K8 (Fenster stört): Prüfung ohne Fenster.
