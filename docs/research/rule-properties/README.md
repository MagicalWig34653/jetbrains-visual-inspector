# Rule properties: run in a local test IDE (2026-12-23)

PhpStorm 2026.3.1 with its own config folders, window off screen, never activated; a copy of
`test-fixtures/php-site` served by `php -S` with the prepend script. The plugin was built on GitHub from this
branch plus a temporary driver (never merged) that loads the page, clicks the rows and saves the window.
The click in the preview was a real mouse event over the DevTools protocol. The yellow line (German) and the
pink frames were added afterwards and are not part of the plugin.

| File | Check here |
| --- | --- |
| `1-property-*.png` | `.name` shows `font-weight: 600`, line 10, computed 600; the click put the caret on `shop.css:10` |
| `2-overridden-*.png` | `font-weight: 400` of the weaker rule `span` is struck through, computed stays 600 |
| `3-narrow-*.png` | At the default tool window width the properties stand below the rules |

Not checked in a visible IDE, nor in WebStorm by hand.
