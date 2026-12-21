# Vanilla PHP in the Visual Inspector preview

Development only. Never enable this on a production or shared server: it rewrites the HTML your PHP files
produce and the page can ask the IDE to open project files.

## Quick start

1. In the IDE: Tools > "Copy PHP Server Command for Visual Inspector". The plugin writes its bundled
   `visual-inspector-prepend.php` to the IDE system directory (not into your project) and copies a
   `php -S localhost:8000` command with the project as root.
2. Run that command yourself in your web root (PHP 8+). The plugin never starts servers.
3. Continue with "Use in the IDE" below.

Copy the command again after a plugin update, so the script on disk is current. Docker, MAMP and Apache
need the manual setup below, because their paths differ from the host's.

## 1. Enable the prepend script by hand

`php-support/visual-inspector-prepend.php` adds `data-vi-src="path/file.php:OFFSET"` to HTML start tags that
are written as plain markup in `.php` files (outside `<?php ?>`). It never writes files. The source is
`php-support/`; the plugin ships a copy.

```bash
VISUAL_INSPECTOR_DEV=1 php -d auto_prepend_file=/abs/path/to/visual-inspector-prepend.php -S localhost:8000
```

- `VISUAL_INSPECTOR_DEV=1` (or ini `visual_inspector.dev=1`) switches it on; without it the script does nothing.
- `VISUAL_INSPECTOR_ROOT` (or `visual_inspector.root`) is the project root; default is the document root.
  Set it when the IDE project root is above the document root. Attribute paths are relative to this root and
  must equal the paths relative to the IDE project root, so open the folder that contains the PHP root.
- `vendor/`, `node_modules/` and files outside the root are not rewritten.

MAMP or Apache: set `auto_prepend_file` in the `php.ini` of that PHP version and the variable in the
environment of the server. Restart the server; with opcache, reset it after changing settings.

## 2. Docker example

Run from the project root (the folder open in the IDE, containing `php-support/`):

```bash
docker run --rm -p 8000:8000 -v "$PWD":/app:ro -w /app/test-fixtures/php-site \
  -e VISUAL_INSPECTOR_DEV=1 -e VISUAL_INSPECTOR_ROOT=/app \
  php:8.5-cli php -d auto_prepend_file=/app/php-support/visual-inspector-prepend.php -S 0.0.0.0:8000
```

`0.0.0.0` is inside the container; Docker publishes it on your machine. For the preview use
`http://localhost:8000/` (and publish with `-p 127.0.0.1:8000:8000` to keep it off the network).

## 3. Use in the IDE

1. Run "Open Local Server Page in Visual Inspector" (Tools menu or editor context menu), type the page URL, press Enter.
2. The page loads without the inspector. Press "Trust this origin" and confirm once; the page reloads with
   the overlay. Trust is per exact `scheme://host:port`, stored per project, and revocable with the same
   button. The plugin never starts servers.
3. Click an element to open its source. In a `.php` file, "Highlight in Visual Inspector Preview" works when
   the page contains elements from that file (matched by the attribute paths, not the URL).

## Limits (ADR 0004, 0011)

- Only static markup in `.php` files is mapped. HTML from `echo`, heredocs, `printf` and template engines
  (Twig, Blade, compiled or cached templates) has no location; the inspector offers the nearest mapped
  ancestor, labeled. Tag names split by PHP get none.
- Offsets refer to the file **on disk** at render time, not to the editor buffer. Save and reload the preview
  after editing. Reason: PHP runs in the user's own process and reads from disk; handing it the buffer would
  need writing files (the plugin never does) or an IDE service the server asks (a new channel and attack
  surface). Static HTML does not have this limit, because the IDE itself serves it from the buffer.
- While the script is enabled, opcache is off for each request (`ini_set('opcache.enable', '0')`), so it
  neither keeps rewritten code nor serves code without attributes. Requests are slower. Not covered:
  `opcache.preload` (preloaded files are compiled before the script and get no attributes), and a server
  where `php_admin_value` locks `opcache.enable`: reset opcache there after changing the setting.
- A UTF-8 BOM is handled: offsets match the IDE document, which has none.
- The response HTML changes: pages that hash their own output, or AJAX fragments built from inline HTML, may break.
- In WebStorm, which has no PHP support, highlighting from a `.php` file parses its text with the PHP blocks
  blanked; a `?>` inside a PHP string can confuse that. PhpStorm uses its own PHP views.
- Automatically tested with the `php -S` server (PHP 8.5 and 8.6; CI: the runner's PHP). php-fpm, Apache,
  Windows and PHP below 8 are untested.
