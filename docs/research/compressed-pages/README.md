# Komprimierte PHP-Seiten: Durchlauf in einer Test-IDE (2026-12-25)

IntelliJ IDEA 2026.2.3 (Ersatz für PhpStorm) unter Xvfb auf GitHub, erfundene Seiten auf Basis von
`test-fixtures/php-site`, `php -S`. „Vorher“ ist das PHP-Skript von `main`, „Nachher“ das neue. Gesteuert von
einem Wegwerf-Treiber, der nie zusammengeführt wird.

| Bild | Hier prüfen |
| --- | --- |
| `1-closed-dark.png` | Seite schließt ihre Komprimierung selbst: `settings.php` fehlt vorher, steht nachher da |
| `2-stacked-light.png` | Seite lässt einen leeren Puffer offen: dasselbe |
| `3-click-settings-php.png` | Klick auf `settings.php` hat die Datei links im Editor geöffnet |
