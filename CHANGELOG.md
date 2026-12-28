# Changelog

## Unreleased

- The status line under the preview says in plain words what a click did, without internal codes, and wraps in a narrow tool window.
- PHP pages that compress their output keep their list of included files, also when they close the compressing
  buffer themselves, leave a buffer open above it or compress with their own `gzencode` callback.
- "Inspect: off" stays off after a reload, a save or a page change.
- A bar above the preview lists the files of the page (the page, PHP includes, stylesheets, your scripts); a click opens the file.
- The PHP support ends pages that have markup with one HTML comment naming the included files.
- Window widths above the preview (Phone, Tablet, Desktop, full) and one bar per `@media` width boundary of the
  page: a click sets the width, the link beside a bar opens the rule. A bar says "applies" only when the whole
  query does, stylesheets the page may not read are named, and the bars stay while the page reloads.
- In a narrow tool window the buttons move below the address field instead of hiding it.
- A highlight scrolls the page to the framed element, and frames stay on their elements when the preview is resized or scrolled.
- A highlight can be removed: Escape in the preview, or "Remove Highlight from Visual Inspector Preview".
- With inspect mode on, Alt+arrow keys choose an element in the preview and Enter opens it.
- Before the first page the preview says what to do.
- `localhost:8000/page.php` works without typing `http://`.
- Pages the plugin opens itself show a short address, and the trust dialog preselects "Cancel".
- A rejected address names its reason at the address field (empty, `https`, or not this computer).
- "Highlight removed" appears only when frames were removed, after Escape too.
- The start text names the right place for HTML files and the keys for choosing elements.
- The example address in the empty field is easier to read.

## 0.1.0 (2026-12-24)

First release. Early development; requires WebStorm or PhpStorm 2026.2 or newer.

### New

- Preview tool window for static HTML files and local server pages (per-origin trust).
- Hover highlighting and click to jump to the source line.
- Highlight an element from the editor, with "Next Instance" for repeated ones.
- CSS rules of a clicked element with their lines; properties of a rule with computed values.
- Live preview of changes in `.css` files.
- Vanilla PHP pages through a development-only prepend script.
- Vue 3 components on the Vite dev server (component level).
- A highlight is reported only when the page really framed something, with the number of places; otherwise a warning says that nothing matched.
- "Opened …" is shown only when the file really opened.
- Go reloads the same address again.
- A page that does not load, for example because the web server is not running, says so and names the next step.
