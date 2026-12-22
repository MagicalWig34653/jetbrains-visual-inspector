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

Second run (same setup, after the review fixes). Flow per theme: click "Coffee", open the second rule, type three
lines above the rules and a colour, save, take the picture 2 s later, open the first rule, switch Inspect off.

| File | Check here |
| --- | --- |
| `1-before-change-*.png` | Before: the list names lines 14 and 9, the second row opened line 9 |
| `2a-after-save-*.png` | Directly after saving: the preview keeps font and white background, names are pink |
| `2-second-jump-*.png` | The list names 17 and 12, the first row opens line 17 |
| `3-inspect-off-*.png` | The button reads "Inspect: off" |

No page screenshot or other forced repaint happened before these pictures; after them the page's computed
styles were read (colour and margin correct each time). Contrast of file and line in the list, from the pixels:
19.8:1 light, 10.6:1 dark.

Stale or unstyled preview pictures seen in the offscreen test IDE, both after saving:

- Before the fix `9dd4fb9`: in the first full run all four pictures after saving (both themes) lacked the
  imported `base.css`. The pictures committed then came from a later run in which a page screenshot had forced a
  repaint first. One cause was real and is fixed: live CSS switched the linked stylesheet off before the
  `@import` of its replacement had arrived.
- After the fix: one run showed the colour from before typing in its two light pictures after saving (page not
  read at that moment). Not seen again: all 42 pictures after saving in two measuring runs and all 12 in the run
  above were current, with the page correct each time.

Not checked in a visible IDE.

The German line at the top of each image was added by the driver and is not part of the plugin.
