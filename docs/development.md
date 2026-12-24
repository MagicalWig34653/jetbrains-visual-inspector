# Development

## Prerequisites

| Tool | Version | Notes |
| --- | --- | --- |
| JDK to run Gradle | 21 or newer | JDK 26 confirmed locally |
| Node.js | 24 or newer | Runs TypeScript tests through native type stripping; also runs the hooks |
| Git, GitHub CLI | current | `gh` only for repository operations |

`./scripts/verify.sh` checks `node`, `npm`, a JDK and `node_modules` first and exits 127 naming what is missing; any later failure names its step. Run `npm ci` once before it. `--full` also needs network access for the IDE downloads and the Plugin Verifier.

Gradle needs no installation; use the wrapper. If no JDK 25 is installed, the Foojay resolver
downloads one. If that download fails, install a JDK 25 or pass one explicitly:
`./gradlew build -Porg.gradle.java.installations.paths=/path/to/jdk-25/home`, or
`JDK25_HOME=/path/to/jdk-25/home ./scripts/verify.sh`.

If Foojay and the wrapper download both fail (GitHub release downloads returned HTTP 502 to 504),
and Docker is available, `scripts/gradle-docker.sh build` runs Gradle in a `eclipse-temurin:25-jdk`
container. It needs Gradle 9.8.1 cached on the host once and writes to the Docker volume
`vi-gradle-home`. The `plugin/.intellijPlatform` directory is shared with the host and then holds
Linux IDE downloads.

Gradle stores its distribution, the JDK toolchain and the downloaded IDEs in `~/.gradle` and
`plugin/.intellijPlatform`. Expect several gigabytes, more with the Plugin Verifier.

## Toolchain versions

Decided in ADR 0003, taken from the official plugin template (commit in `THIRD-PARTY-NOTICES.md`).

| Component | Version |
| --- | --- |
| IntelliJ Platform target | WebStorm 2026.2.3, `since-build` 262, no `until-build` |
| Plugin Verifier targets | PhpStorm 2026.2.3, WebStorm 2026.3 |
| Java (toolchain) | 25 |
| Kotlin | 2.4.21 |
| Gradle (wrapper) | 9.8.1 |
| IntelliJ Platform Gradle Plugin | 2.19.0 |
| TypeScript | 7.x |

## Commands

```bash
npm ci                        # install TypeScript dependencies
./scripts/verify.sh           # everything except the Plugin Verifier
./scripts/verify.sh --full    # including the Plugin Verifier

npm run typecheck
npm test
npm run test:e2e   # Vue app in a real browser: Google Chrome, Playwright's Chromium or CHROME_PATH
npm run test:hooks            # tests for the Claude Code hooks
npm run check:repo            # agent setup and required documents
npm run check:secrets         # secret scan over tracked files

npm run build:inspector -w browser-extension   # before the plugin build; see below

cd plugin
./gradlew build               # compile, test, package to build/distributions/
./gradlew test
./gradlew verifyPlugin
./gradlew runIde              # start a sandbox WebStorm with the plugin
```

## Inspector bundle in the plugin

The plugin serves `browser-extension/dist/inspector.js` (git-ignored). Run
`npm run build:inspector -w browser-extension` on the host before `./gradlew build` or `runIde`;
Gradle copies the file into the plugin resources `visualinspector/` if it exists, so Gradle itself
(and `scripts/gradle-docker.sh`) never needs node. If it is missing, Gradle prints a warning and the
preview shows "inspector.js is not packaged" instead of inspecting. CI and `scripts/verify.sh` build it first.

## Layout

| Path | Content |
| --- | --- |
| `plugin/` | Self-contained Gradle project for the IDE plugin |
| `browser-extension/` | npm workspace; extension and DOM inspector (scaffold) |
| `framework-adapters/` | One npm workspace per adapter (none yet) |
| `test-fixtures/` | Sample web projects for tests |
| `scripts/` | Verification scripts |
| `.claude/` | Project-local agents, skills, hooks, settings |
| `docs/` | Project knowledge |

## Continuous integration

`.github/workflows/ci.yml` runs on pushes to `main` and on pull requests:

- `repository`: repository check, secret scan, hook tests, TypeScript typecheck and tests.
- `plugin`: Gradle wrapper validation, build with tests, Plugin Verifier.

`.github/workflows/release.yml` publishes a GitHub release. No Marketplace job exists, deliberately.

## Releases

1. On a branch: set `version` in `plugin/gradle.properties`, add `## <version> (<date>)` to `CHANGELOG.md`,
   merge into `main` with green CI.
2. `git tag v<version> <commit on main> && git push origin v<version>`.
3. The workflow builds, tests and verifies, then attaches the plugin ZIP and `updatePlugins.xml`
   (`scripts/release.mjs`) to the release.

The IDE's repository address never changes, it follows the latest release:
`https://github.com/MagicalWig34653/jetbrains-visual-inspector/releases/latest/download/updatePlugins.xml`

## Visual Inspector shortcuts

Default (all keymaps incl. macOS): `Ctrl+Alt+Shift+.` Highlight in Visual Inspector Preview, `Ctrl+Alt+Shift+,`
Next Instance. Chosen from punctuation keys because the letter combos with these modifiers are mostly taken;
not machine-checked against the keymap. Rebind under Settings > Keymap if the IDE reports a conflict.
Inspect mode starts on; the toolbar "Inspect" toggle and Alt+click in the page both switch it and stay in sync.
