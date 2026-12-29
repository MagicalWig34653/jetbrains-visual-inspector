# Hinweis „Clicks are off.“ über der Seite (H-6, Karte 3B812633): Lauf in einer IDE (2026-12-29)

IntelliJ IDEA 2026.2.3 (Ersatz für PhpStorm) auf virtuellem Bildschirm bei GitHub, kein Fenster auf einem Mac.
Projekt `test-fixtures/php-site`, PHP-Server mit dem mitgelieferten Skript, echte Mausklicks. Ein Testtreiber auf
einem Wegwerf-Zweig (nie in `main`, Lauf 52471312573) hat bedient und die Bilder aufgenommen.

| Bild | Hier prüfen |
| --- | --- |
| [untrusted-light](untrusted-light.png), [untrusted-dark](untrusted-dark.png) | Hinweis mit „Trust …“ oben; nach dem Erlauben weg |
| [narrow](narrow.png) | Fenster 330 px, hell und dunkel: Hinweis und Link ganz lesbar |
| [confirm](confirm.png) | Klick auf den Link: die bestehende Rückfrage (ADR 0010), „Cancel“ vorausgewählt |
| [clicked](clicked.png) | Danach Klick auf „Shop“: `shop.php` Zeile 20 |
| [keyboard-focus-dark](keyboard-focus-dark.png) | Vom Adressfeld viermal Tab: der Link hat sichtbar den Fokus |

Im selben Lauf (Protokoll): Nach „Revoke trust“ steht der Hinweis wieder da; lädt eine Seite nicht
(`localhost:8799`), ist er weg.

Nicht geprüft: WebStorm und PhpStorm von Hand, VoiceOver, vergrößerte IDE-Schrift, Fenster unter 330 px.
