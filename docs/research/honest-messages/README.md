# Honest messages: run in an IDE (2026-12-24)

IntelliJ IDEA 2026.2.3 on a virtual screen on GitHub (no window on any Mac), a copy of
`test-fixtures/php-site`. A temporary driver on a throwaway branch (never merged) typed the address, loaded it,
ran "Highlight in Preview" and saved the screen; it also let the plugin run in IDEA (it is limited to WebStorm
and PhpStorm). The plugin code is otherwise the one of this change.

| Files (`-light`, `-dark`) | Check here (right side, "Visual Inspector") |
| --- | --- |
| `1-server-off` | No server on port 8765: what is missing and the next step, status "Page not loaded" |
| `2-narrow` | Very narrow tool window: the same text wraps and stays complete |
| `3-server-stopped` | A page was loaded, the server was stopped, Go pressed: the old page gives way to the message, no old warning |
| `4-no-match` | Highlighting a line the page does not render: warning and status say nothing matched |
| `5-highlight-found` | Only when the page framed something: "Highlighted shop.php, line 20 in 1 place", no old warning |

Text contrast of the message, measured in the pictures: 18.7:1 light, 10.3:1 dark.
Not checked in PhpStorm or WebStorm by hand, and not with an enlarged IDE font.
