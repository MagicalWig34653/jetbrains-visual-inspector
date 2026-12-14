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
