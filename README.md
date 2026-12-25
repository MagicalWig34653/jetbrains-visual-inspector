# JetBrains Visual Inspector

An open-source plugin for WebStorm and PhpStorm that connects rendered web pages and their source
code in both directions, inspired by Dreamweaver's Live View and Inspect Mode.

This is an independent community project. It is not affiliated with or endorsed by JetBrains. The
plugin's display name is **Visual Inspector**.

> **Status: early development (0.1.0).** It works for the cases below, has mostly been tested
> automatically and is not on the JetBrains Marketplace; it is offered through GitHub releases.

## Features

- **Preview** in a tool window inside the IDE (JCEF).
- **Jump to source:** hover to see which element you are on, click to open its line.
- **Editor to preview:** "Highlight in Visual Inspector Preview" frames the element for the code at
  the cursor; "Next Instance" steps through repeated ones; Escape in the preview removes the frames.
- **Keyboard:** with inspect mode on, Alt+arrow keys choose an element and Enter opens it.
- **CSS rules and properties:** after a click, the rules of the element with their lines, the
  properties of the chosen rule with computed values and overridden ones struck through. Changes in
  `.css` files show while you type.
- **Related files:** a bar above the preview lists the page, its PHP includes, stylesheets and your own
  scripts; a click opens the file.
- **Sources:** static HTML files, local PHP pages ([docs/php.md](docs/php.md)) and Vue 3 on the Vite
  dev server, at component level ([docs/vue.md](docs/vue.md)).

The plugin only navigates. It never modifies your code and starts no servers.

Not there yet: Chrome and Firefox extension, React and Svelte adapters. Not planned: visual page
editing, a website builder, cloud services or user accounts. Limits: [docs/php.md](docs/php.md),
[docs/vue.md](docs/vue.md) and [`docs/current-state.md`](docs/current-state.md). Changes per
version: [`CHANGELOG.md`](CHANGELOG.md).

## Installation

Needs WebStorm or PhpStorm 2026.2 or newer.

1. In the IDE: Settings > Plugins > gear icon > "Manage Plugin Repositories…", add this address and confirm:

   ```text
   https://github.com/MagicalWig34653/jetbrains-visual-inspector/releases/latest/download/updatePlugins.xml
   ```

2. In Settings > Plugins, search for "Visual Inspector". It is listed below the Marketplace results, under
   the repository address. Click "Install", accept the notice about third-party plugins if the IDE shows
   one, and restart.

Updates then show up in Settings > Plugins like any other plugin update. If the plugin was installed
from disk before, the IDE may first ask where to get its updates from; choose the address above. Without the repository, download
the ZIP from the [latest release](https://github.com/MagicalWig34653/jetbrains-visual-inspector/releases/latest)
and use gear icon > "Install Plugin from Disk…".

For an HTML file, use "Open Current HTML File in Visual Inspector" in the editor context menu (submenu
"Visual Inspector").

### Build it yourself

JDK 21 or newer to run Gradle, Node.js 24 or newer:

```bash
git clone https://github.com/MagicalWig34653/jetbrains-visual-inspector.git
cd jetbrains-visual-inspector
npm ci
npm run build:inspector -w browser-extension   # without it the preview cannot inspect
cd plugin && ./gradlew buildPlugin             # ZIP in build/distributions/
```

## Architecture

```text
JetBrains IDE: Kotlin plugin              Web page: TypeScript
  JCEF preview                  bridge      DOM inspector
  Bridge endpoint, validation  <------->    Framework adapter
  Source resolver, navigation               (DOM element -> source location)
```

See [`docs/architecture.md`](docs/architecture.md) and [`docs/decisions/`](docs/decisions/).

## Repository layout

| Path | Content |
| --- | --- |
| `plugin/` | IntelliJ Platform plugin (Kotlin, Gradle) |
| `browser-extension/` | DOM inspector (TypeScript); the browser extension itself is not built |
| `framework-adapters/` | Framework adapters (`vue/`) |
| `test-fixtures/` | Sample projects for tests |
| `docs/` | Architecture, decisions, roadmap, status |
| `.claude/` | Project-local Claude Code agents, skills and hooks |

## Development

Same requirements as for building it yourself.

```bash
npm ci
./scripts/verify.sh           # all checks
cd plugin && ./gradlew runIde # start a sandbox WebStorm with the plugin
```

More in [`docs/development.md`](docs/development.md). The first Gradle run downloads an IDE and
needs several gigabytes.

## License

[MIT](LICENSE). Some files are under other licenses; see
[`THIRD-PARTY-NOTICES.md`](THIRD-PARTY-NOTICES.md).
