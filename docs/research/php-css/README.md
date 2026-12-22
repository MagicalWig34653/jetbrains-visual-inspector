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

The German line at the top of each image was added by the driver and is not part of the plugin.
