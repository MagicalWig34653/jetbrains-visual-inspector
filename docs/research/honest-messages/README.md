# Honest messages: run in an IDE (2026-12-24)

IntelliJ IDEA 2026.2.3 on a virtual screen on GitHub (no window on any Mac), a copy of
`test-fixtures/php-site`. A temporary driver on a throwaway branch (never merged) typed the address, loaded it,
ran "Highlight in Preview" and saved the screen; it also let the plugin run in IDEA (it is limited to WebStorm
and PhpStorm). The plugin code is otherwise the one of this change.

| File | Check here |
| --- | --- |
| `1-server-not-running-dark.png` | Right side, Visual Inspector: no server on port 8765, so it says what is missing and what to do; status line "Page not loaded" |
| `2-server-running-highlight-dark.png` | Server started, Go pressed: only now the heading is framed and the status says "Highlight sent" (the yellow warning is left over from before the server ran) |

Not checked in PhpStorm or WebStorm by hand.
