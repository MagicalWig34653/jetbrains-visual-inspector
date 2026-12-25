# Leiste „verwandte Dateien“: Durchlauf in einer Test-IDE (2026-12-25)

IntelliJ IDEA 2026.2.3 (Ersatz für PhpStorm) unter Xvfb auf GitHub, erfundene Beispielseite
`test-fixtures/php-site`, `php -S` mit dem PHP-Skript, echte Mausklicks. Gesteuert von einem Wegwerf-Treiber, der
nie zusammengeführt wird. Stand: nach dem Zusammenführen mit PR 21. Die Knöpfe für Fensterbreiten und der violette Balken
unter der Leiste stammen von dort.

| Bild | Hier prüfen |
| --- | --- |
| `1-bar-light.png`, `1-bar-dark.png` | Unter der Adresse stehen die Dateien der Seite `shop.php` |
| `2-click-base-css.png` | Klick auf `base.css` hat die Datei links im Editor geöffnet |
| `3-click-menu-php.png` | Dasselbe für die eingebundene `menu.php` |
| `4-no-page-dark.png` | Ohne Seite gibt es keine Leiste |
| `5-narrow-dark.png` | Schmales Fenster: die Leiste bricht um; nach Tippen in `shop.css` steht sie unverändert |
| `6-many-narrow-light.png` | 28 Dateien: drei ganze Zeilen, der Rest wird gescrollt |
| `7-server-stopped-light.png` | Server aus: keine Leiste, nur die Meldung |
