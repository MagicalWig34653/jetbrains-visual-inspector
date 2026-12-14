# 0011: PHP support ships with the plugin; the user runs PHP

Status: Accepted (2026-12-14, taken by the agent within the task; the owner may overrule)

## Context

`php-support/visual-inspector-prepend.php` existed only in this repository; users of the plugin had no way to
get it (backlog 16).

## Decision

- The plugin bundles that one script (Gradle copies it from `php-support/`, no second copy in git).
- "Copy PHP Server Command" writes it to the IDE system directory and copies a `php -S` command. The plugin
  starts no process and writes nothing into the project.
- Offsets keep coming from disk; unsaved buffers are a documented limit (`docs/php.md`).
- The script turns opcache off for requests it rewrites, instead of asking the user to reset the cache.
- Without an HTML view of `.php` (WebStorm) highlighting parses the text with PHP blocks blanked.

## Consequences

No adapter interface yet: with one server-side adapter there is nothing to abstract. It comes with the Vue
adapter (backlog 17), when a second implementation shows what is shared.
