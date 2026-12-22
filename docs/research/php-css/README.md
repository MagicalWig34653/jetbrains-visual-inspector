# PHP and CSS: run in the local test IDE (2026-12-22)

WebStorm 2026.2.3 (`runIde`, window off screen, never activated), a copy of `test-fixtures/php-site` served by
`php -S` with the prepend script, real mouse events in the preview over the DevTools protocol. A temporary,
uncommitted driver typed the address, trusted the origin, edited the stylesheet and saved the window images,
because screen capture was not available. Each step in the light and the dark theme:

| File | Check here |
| --- | --- |
| `0-empty-*.png` | Before the first click: PHP file left, preview right, no rules listed |
| `1-click-php-*.png` | The click in the preview put the caret on the PHP line; the CSS rules are listed below the preview |
| `2-click-css-*.png` | Choosing a row of the list opened the stylesheet at that rule |
| `3-css-live-*.png` | Colour and size typed into the CSS, not saved: the preview already shows them |
| `4-highlight-from-css-*.png` | "Highlight" from the CSS selector frames all matching elements |

Second run (same setup, after the review fixes): three lines typed above the rules and saved, then the list
used again.

| File | Check here |
| --- | --- |
| `1-before-change-*.png` | Before: the list names lines 14 and 9, the second row opened line 9 |
| `2-second-jump-*.png` | After typing and saving: the list names 17 and 12, the first row opens line 17 |
| `3-inspect-off-*.png` | The button reads "Inspect: off" |

Contrast of file and line in the list, from the pixels: 19.8:1 light, 10.6:1 dark. In the offscreen test IDE
the window image once showed a stale preview frame after saving; the page's styles were correct and a forced
repaint showed them. Not checked in a visible IDE.

The German line at the top of each image was added by the driver and is not part of the plugin.
